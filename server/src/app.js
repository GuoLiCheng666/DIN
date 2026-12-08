'use strict';

const fs = require('node:fs');
const path = require('node:path');
const http = require('node:http');
const { URL } = require('node:url');
const { hashPassword, verifyPassword, signToken, verifyToken } = require('./auth');
const { calculateStreakDays, formatIsoDate } = require('./db');
const { saveBase64Image, contentTypeForExt } = require('./upload');

const MAX_BODY_BYTES = 8 * 1024 * 1024; // 8MB (支持上传 Base64 图片)

function sendJson(res, status, data) {
  const body = JSON.stringify(data);
  res.writeHead(status, {
    'Content-Type': 'application/json; charset=utf-8',
    'Access-Control-Allow-Origin': '*',
    'Access-Control-Allow-Headers': 'Content-Type, Authorization',
    'Access-Control-Allow-Methods': 'GET, POST, PATCH, DELETE, OPTIONS'
  });
  res.end(body);
}

function readJsonBody(req) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let total = 0;
    req.on('data', (chunk) => {
      total += chunk.length;
      if (total > MAX_BODY_BYTES) {
        reject(new Error('请求体过大'));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => {
      const raw = Buffer.concat(chunks).toString('utf8').trim();
      if (!raw) {
        resolve({});
        return;
      }
      try {
        resolve(JSON.parse(raw));
      } catch {
        reject(new Error('无效的 JSON 请求格式'));
      }
    });
    req.on('error', reject);
  });
}

function extractUser(req, db) {
  const authHeader = req.headers.authorization || '';
  if (!authHeader.startsWith('Bearer ')) return null;
  const payload = verifyToken(authHeader.slice(7).trim());
  if (!payload || !payload.uid) return null;
  const user = db
    .prepare('SELECT id, username, nickname, bio, avatar_color_hex, avatar_url, created_at FROM users WHERE id = ?')
    .get(payload.uid);
  return user || null;
}

function serializeUser(db, user) {
  const streakDays = calculateStreakDays(db, user.id);
  const totalCheckins = db.prepare('SELECT COUNT(*) AS cnt FROM checkins WHERE user_id = ?').get(user.id).cnt;
  const postCount = db.prepare('SELECT COUNT(*) AS cnt FROM posts WHERE user_id = ?').get(user.id).cnt;
  return {
    id: user.id,
    username: user.username,
    nickname: user.nickname,
    bio: user.bio,
    avatarColorHex: user.avatar_color_hex,
    avatarUrl: user.avatar_url || null,
    streakDays,
    totalCheckins,
    postCount
  };
}

function createServer({ db, uploadDir }) {
  return http.createServer(async (req, res) => {
    try {
      if (req.method === 'OPTIONS') {
        res.writeHead(204, {
          'Access-Control-Allow-Origin': '*',
          'Access-Control-Allow-Headers': 'Content-Type, Authorization',
          'Access-Control-Allow-Methods': 'GET, POST, PATCH, DELETE, OPTIONS'
        });
        res.end();
        return;
      }

      const urlObj = new URL(req.url, 'http://localhost');
      const pathname = urlObj.pathname;

      // 静态图片访问 /uploads/<filename>
      if (req.method === 'GET' && pathname.startsWith('/uploads/')) {
        const safeName = path.basename(pathname);
        const fullPath = path.join(uploadDir, safeName);
        if (!fs.existsSync(fullPath)) {
          sendJson(res, 404, { error: '图片不存在' });
          return;
        }
        res.writeHead(200, {
          'Content-Type': contentTypeForExt(safeName),
          'Cache-Control': 'public, max-age=2592000'
        });
        fs.createReadStream(fullPath).pipe(res);
        return;
      }

      // 健康检查
      if (req.method === 'GET' && pathname === '/api/v1/health') {
        const userCount = db.prepare('SELECT COUNT(*) AS cnt FROM users').get().cnt;
        const postCount = db.prepare('SELECT COUNT(*) AS cnt FROM posts').get().cnt;
        sendJson(res, 200, {
          status: 'ok',
          service: 'DIN 动印多人社区后端',
          version: '2.1.0',
          users: userCount,
          posts: postCount
        });
        return;
      }

      // 注册
      if (req.method === 'POST' && pathname === '/api/v1/auth/register') {
        const body = await readJsonBody(req);
        const username = String(body.username || '').trim().toLowerCase();
        const password = String(body.password || '');
        const nickname = String(body.nickname || '').trim() || username;

        if (!/^[a-z0-9_]{3,24}$/.test(username)) {
          sendJson(res, 400, { error: '账号需为 3~24 位字母、数字或下划线' });
          return;
        }
        if (password.length < 6) {
          sendJson(res, 400, { error: '密码长度至少 6 位' });
          return;
        }

        const existing = db.prepare('SELECT id FROM users WHERE username = ?').get(username);
        if (existing) {
          sendJson(res, 409, { error: '该账号已被注册，请更换或直接登录' });
          return;
        }

        const palette = [0xfff26d4b, 0xff2f9e77, 0xff3a9bdc, 0xff7b6cf6, 0xffe5922e];
        const color = palette[Math.floor(Math.random() * palette.length)];
        const now = Date.now();
        const uid = db
          .prepare(
            'INSERT INTO users (username, password_hash, nickname, bio, avatar_color_hex, created_at) VALUES (?, ?, ?, ?, ?, ?)'
          )
          .run(username, hashPassword(password), nickname.slice(0, 16), '慢慢来，保持节奏就是胜利', color, now)
          .lastInsertRowid;

        const user = db.prepare('SELECT * FROM users WHERE id = ?').get(uid);
        const token = signToken({ uid: user.id, username: user.username });
        sendJson(res, 201, { token, user: serializeUser(db, user) });
        return;
      }

      // 登录
      if (req.method === 'POST' && pathname === '/api/v1/auth/login') {
        const body = await readJsonBody(req);
        const username = String(body.username || '').trim().toLowerCase();
        const password = String(body.password || '');

        const user = db.prepare('SELECT * FROM users WHERE username = ?').get(username);
        if (!user || !verifyPassword(password, user.password_hash)) {
          sendJson(res, 401, { error: '账号或密码不正确' });
          return;
        }

        const token = signToken({ uid: user.id, username: user.username });
        sendJson(res, 200, { token, user: serializeUser(db, user) });
        return;
      }

      // 获取当前登录用户
      if (req.method === 'GET' && pathname === '/api/v1/auth/me') {
        const user = extractUser(req, db);
        if (!user) {
          sendJson(res, 401, { error: '请先登录云端账号' });
          return;
        }
        sendJson(res, 200, { user: serializeUser(db, user) });
        return;
      }

      // 更新当前用户资料
      if (req.method === 'PATCH' && pathname === '/api/v1/auth/me') {
        const user = extractUser(req, db);
        if (!user) {
          sendJson(res, 401, { error: '请先登录云端账号' });
          return;
        }
        const body = await readJsonBody(req);
        const nextNickname = String(body.nickname ?? user.nickname).trim().slice(0, 16) || user.nickname;
        const nextBio = String(body.bio ?? user.bio).trim().slice(0, 50) || user.bio;
        const nextAvatar = body.avatarUrl !== undefined ? body.avatarUrl : user.avatar_url;

        db.prepare('UPDATE users SET nickname = ?, bio = ?, avatar_url = ? WHERE id = ?').run(
          nextNickname,
          nextBio,
          nextAvatar || null,
          user.id
        );
        const updated = db.prepare('SELECT * FROM users WHERE id = ?').get(user.id);
        sendJson(res, 200, { user: serializeUser(db, updated) });
        return;
      }

      // 图片上传
      if (req.method === 'POST' && pathname === '/api/v1/uploads/image') {
        const user = extractUser(req, db);
        if (!user) {
          sendJson(res, 401, { error: '上传图片前请先登录' });
          return;
        }
        const body = await readJsonBody(req);
        try {
          const relativeUrl = saveBase64Image(uploadDir, body.imageBase64);
          sendJson(res, 201, { url: relativeUrl });
        } catch (err) {
          sendJson(res, 400, { error: err.message });
        }
        return;
      }

      // 获取打卡记录与连续天数
      if (req.method === 'GET' && pathname === '/api/v1/checkins') {
        const user = extractUser(req, db);
        if (!user) {
          sendJson(res, 401, { error: '请先登录' });
          return;
        }
        const month = urlObj.searchParams.get('month');
        const rows = month
          ? db
              .prepare('SELECT * FROM checkins WHERE user_id = ? AND date LIKE ? ORDER BY date DESC')
              .all(user.id, `${month}%`)
          : db.prepare('SELECT * FROM checkins WHERE user_id = ? ORDER BY date DESC LIMIT 60').all(user.id);

        const streakDays = calculateStreakDays(db, user.id);
        const totalDays = db.prepare('SELECT COUNT(*) AS cnt FROM checkins WHERE user_id = ?').get(user.id).cnt;
        sendJson(res, 200, {
          streakDays,
          totalDays,
          checkins: rows.map((r) => ({
            id: r.id,
            date: r.date,
            mood: r.mood,
            note: r.note,
            habitsSummary: r.habits_summary,
            waterCups: r.water_cups,
            workoutMinutes: r.workout_minutes,
            createdAt: r.created_at
          }))
        });
        return;
      }

      // 提交/更新今日打卡
      if (req.method === 'POST' && pathname === '/api/v1/checkins') {
        const user = extractUser(req, db);
        if (!user) {
          sendJson(res, 401, { error: '请先登录云端账号' });
          return;
        }
        const body = await readJsonBody(req);
        const date = String(body.date || formatIsoDate(new Date())).trim();
        if (!/^\d{4}-\d{2}-\d{2}$/.test(date)) {
          sendJson(res, 400, { error: '日期格式应为 yyyy-MM-dd' });
          return;
        }
        const mood = String(body.mood || '元气满满').trim().slice(0, 20);
        const note = String(body.note || '').trim().slice(0, 120);
        const habitsSummary = String(body.habitsSummary || '').trim().slice(0, 100);
        const waterCups = Math.max(0, Math.min(30, Number(body.waterCups) || 0));
        const workoutMinutes = Math.max(0, Math.min(600, Number(body.workoutMinutes) || 0));
        const now = Date.now();

        db.prepare(
          `INSERT INTO checkins (user_id, date, mood, note, habits_summary, water_cups, workout_minutes, created_at)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?)
           ON CONFLICT(user_id, date) DO UPDATE SET
             mood = excluded.mood,
             note = excluded.note,
             habits_summary = excluded.habits_summary,
             water_cups = excluded.water_cups,
             workout_minutes = excluded.workout_minutes`
        ).run(user.id, date, mood, note, habitsSummary, waterCups, workoutMinutes, now);

        const streakDays = calculateStreakDays(db, user.id);
        const totalDays = db.prepare('SELECT COUNT(*) AS cnt FROM checkins WHERE user_id = ?').get(user.id).cnt;
        sendJson(res, 200, {
          date,
          mood,
          note,
          habitsSummary,
          streakDays,
          totalDays
        });
        return;
      }

      // 本周一起打卡的社区伙伴暖心榜（不卷强度，只鼓励出勤）
      if (req.method === 'GET' && pathname === '/api/v1/leaderboard/checkins') {
        const sevenDaysAgo = formatIsoDate(new Date(Date.now() - 6 * 86400_000));
        const rows = db
          .prepare(
            `SELECT u.id, u.nickname, u.avatar_color_hex, u.avatar_url,
                    COUNT(c.id) AS week_checkins
             FROM users u
             INNER JOIN checkins c ON c.user_id = u.id AND c.date >= ?
             GROUP BY u.id
             ORDER BY week_checkins DESC, u.id ASC
             LIMIT 12`
          )
          .all(sevenDaysAgo);

        sendJson(res, 200, {
          buddies: rows.map((r) => ({
            userId: r.id,
            nickname: r.nickname,
            avatarColorHex: r.avatar_color_hex,
            avatarUrl: r.avatar_url || null,
            weekCheckins: r.week_checkins,
            streakDays: calculateStreakDays(db, r.id)
          }))
        });
        return;
      }

      // 获取社区帖子流（支持 filter=all|saved|mine，未登录也可浏览广场）
      if (req.method === 'GET' && pathname === '/api/v1/posts') {
        const currentUser = extractUser(req, db);
        const filter = urlObj.searchParams.get('filter') || 'all';
        const limit = Math.max(1, Math.min(50, Number(urlObj.searchParams.get('limit')) || 30));
        const offset = Math.max(0, Number(urlObj.searchParams.get('offset')) || 0);

        let rows;
        if (filter === 'saved' && currentUser) {
          rows = db
            .prepare(
              `SELECT p.*, u.nickname, u.bio, u.avatar_color_hex, u.avatar_url
               FROM posts p
               INNER JOIN post_saves s ON s.post_id = p.id AND s.user_id = ?
               INNER JOIN users u ON u.id = p.user_id
               ORDER BY p.created_at DESC
               LIMIT ? OFFSET ?`
            )
            .all(currentUser.id, limit, offset);
        } else if (filter === 'mine' && currentUser) {
          rows = db
            .prepare(
              `SELECT p.*, u.nickname, u.bio, u.avatar_color_hex, u.avatar_url
               FROM posts p
               INNER JOIN users u ON u.id = p.user_id
               WHERE p.user_id = ?
               ORDER BY p.created_at DESC
               LIMIT ? OFFSET ?`
            )
            .all(currentUser.id, limit, offset);
        } else {
          rows = db
            .prepare(
              `SELECT p.*, u.nickname, u.bio, u.avatar_color_hex, u.avatar_url
               FROM posts p
               INNER JOIN users u ON u.id = p.user_id
               ORDER BY p.created_at DESC
               LIMIT ? OFFSET ?`
            )
            .all(limit, offset);
        }

        const likeCountStmt = db.prepare('SELECT COUNT(*) AS cnt FROM post_likes WHERE post_id = ?');
        const isLikedStmt = db.prepare('SELECT 1 FROM post_likes WHERE post_id = ? AND user_id = ?');
        const isSavedStmt = db.prepare('SELECT 1 FROM post_saves WHERE post_id = ? AND user_id = ?');
        const commentsStmt = db.prepare(
          `SELECT c.id, c.post_id, c.user_id, c.content, c.created_at, u.nickname AS author_name
           FROM comments c
           INNER JOIN users u ON u.id = c.user_id
           WHERE c.post_id = ?
           ORDER BY c.created_at ASC`
        );

        const posts = rows.map((p) => {
          const likes = likeCountStmt.get(p.id).cnt;
          const liked = currentUser ? Boolean(isLikedStmt.get(p.id, currentUser.id)) : false;
          const saved = currentUser ? Boolean(isSavedStmt.get(p.id, currentUser.id)) : false;
          const comments = commentsStmt.all(p.id).map((c) => ({
            id: c.id,
            postId: c.post_id,
            authorName: c.author_name,
            content: c.content,
            createdAt: c.created_at,
            isOwnComment: currentUser ? c.user_id === currentUser.id : false
          }));
          const streak = p.checkin_streak || calculateStreakDays(db, p.user_id);

          return {
            id: p.id,
            authorName: p.nickname,
            authorTagline: streak > 0 ? `连续打卡 ${streak} 天` : p.bio,
            authorAvatarColorHex: p.avatar_color_hex,
            authorAvatarUrl: p.avatar_url || null,
            content: p.content,
            imageUrl: p.image_url || null,
            workoutTag: p.workout_tag || null,
            createdAt: p.created_at,
            likeCount: likes,
            isLiked: liked,
            isSaved: saved,
            isOwnPost: currentUser ? p.user_id === currentUser.id : false,
            comments
          };
        });

        sendJson(res, 200, { posts });
        return;
      }

      // 发布动态
      if (req.method === 'POST' && pathname === '/api/v1/posts') {
        const user = extractUser(req, db);
        if (!user) {
          sendJson(res, 401, { error: '发布动态前请先登录云端账号' });
          return;
        }
        const body = await readJsonBody(req);
        const content = String(body.content || '').trim();
        let imageUrl = body.imageUrl ? String(body.imageUrl).trim() : null;
        if (!imageUrl && body.imageBase64) {
          try {
            imageUrl = saveBase64Image(uploadDir, body.imageBase64);
          } catch (err) {
            sendJson(res, 400, { error: err.message });
            return;
          }
        }
        const workoutTag = body.workoutTag ? String(body.workoutTag).trim().slice(0, 80) : null;
        if (!content && !imageUrl) {
          sendJson(res, 400, { error: '请输入文字内容或上传一张打卡图片' });
          return;
        }

        const streak = calculateStreakDays(db, user.id);
        const now = Date.now();
        const postId = db
          .prepare(
            'INSERT INTO posts (user_id, content, image_url, workout_tag, checkin_streak, created_at) VALUES (?, ?, ?, ?, ?, ?)'
          )
          .run(user.id, content.slice(0, 1000), imageUrl, workoutTag, streak, now)
          .lastInsertRowid;

        sendJson(res, 201, { id: postId, imageUrl });
        return;
      }

      // 帖子单资源操作：点赞 / 收藏 / 评论 / 删除
      const postMatch = pathname.match(/^\/api\/v1\/posts\/(\d+)(\/(like|save|comments))?$/);
      if (postMatch) {
        const postId = Number(postMatch[1]);
        const subAction = postMatch[3] || '';
        const existingPost = db.prepare('SELECT * FROM posts WHERE id = ?').get(postId);
        if (!existingPost) {
          sendJson(res, 404, { error: '该动态不存在或已被删除' });
          return;
        }

        if (req.method === 'DELETE' && !subAction) {
          const user = extractUser(req, db);
          if (!user) {
            sendJson(res, 401, { error: '请先登录' });
            return;
          }
          if (existingPost.user_id !== user.id) {
            sendJson(res, 403, { error: '只能删除自己发布的动态' });
            return;
          }
          db.prepare('DELETE FROM posts WHERE id = ?').run(postId);
          sendJson(res, 200, { deleted: true });
          return;
        }

        if (req.method === 'POST' && subAction === 'like') {
          const user = extractUser(req, db);
          if (!user) {
            sendJson(res, 401, { error: '点赞前请先登录' });
            return;
          }
          const already = db
            .prepare('SELECT 1 FROM post_likes WHERE post_id = ? AND user_id = ?')
            .get(postId, user.id);
          if (already) {
            db.prepare('DELETE FROM post_likes WHERE post_id = ? AND user_id = ?').run(postId, user.id);
          } else {
            db.prepare('INSERT INTO post_likes (post_id, user_id, created_at) VALUES (?, ?, ?)').run(
              postId,
              user.id,
              Date.now()
            );
          }
          const likeCount = db.prepare('SELECT COUNT(*) AS cnt FROM post_likes WHERE post_id = ?').get(postId).cnt;
          sendJson(res, 200, { isLiked: !already, likeCount });
          return;
        }

        if (req.method === 'POST' && subAction === 'save') {
          const user = extractUser(req, db);
          if (!user) {
            sendJson(res, 401, { error: '收藏前请先登录' });
            return;
          }
          const already = db
            .prepare('SELECT 1 FROM post_saves WHERE post_id = ? AND user_id = ?')
            .get(postId, user.id);
          if (already) {
            db.prepare('DELETE FROM post_saves WHERE post_id = ? AND user_id = ?').run(postId, user.id);
          } else {
            db.prepare('INSERT INTO post_saves (post_id, user_id, created_at) VALUES (?, ?, ?)').run(
              postId,
              user.id,
              Date.now()
            );
          }
          sendJson(res, 200, { isSaved: !already });
          return;
        }

        if (req.method === 'POST' && subAction === 'comments') {
          const user = extractUser(req, db);
          if (!user) {
            sendJson(res, 401, { error: '评论前请先登录' });
            return;
          }
          const body = await readJsonBody(req);
          const content = String(body.content || '').trim();
          if (!content) {
            sendJson(res, 400, { error: '评论内容不能为空' });
            return;
          }
          const now = Date.now();
          const commentId = db
            .prepare('INSERT INTO comments (post_id, user_id, content, created_at) VALUES (?, ?, ?, ?)')
            .run(postId, user.id, content.slice(0, 300), now)
            .lastInsertRowid;

          sendJson(res, 201, {
            id: commentId,
            postId,
            authorName: user.nickname,
            content: content.slice(0, 300),
            createdAt: now,
            isOwnComment: true
          });
          return;
        }
      }

      // 删除评论
      const commentMatch = pathname.match(/^\/api\/v1\/comments\/(\d+)$/);
      if (commentMatch && req.method === 'DELETE') {
        const user = extractUser(req, db);
        if (!user) {
          sendJson(res, 401, { error: '请先登录' });
          return;
        }
        const commentId = Number(commentMatch[1]);
        const comment = db.prepare('SELECT * FROM comments WHERE id = ?').get(commentId);
        if (!comment) {
          sendJson(res, 404, { error: '评论不存在' });
          return;
        }
        if (comment.user_id !== user.id) {
          sendJson(res, 403, { error: '只能删除自己的评论' });
          return;
        }
        db.prepare('DELETE FROM comments WHERE id = ?').run(commentId);
        sendJson(res, 200, { deleted: true });
        return;
      }

      sendJson(res, 404, { error: '接口不存在' });
    } catch (err) {
      sendJson(res, 500, { error: err.message || '服务器内部错误' });
    }
  });
}

module.exports = { createServer };
