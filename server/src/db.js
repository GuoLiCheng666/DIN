'use strict';

const fs = require('node:fs');
const path = require('node:path');
const { DatabaseSync } = require('node:sqlite');
const { hashPassword } = require('./auth');

function initDatabase(dbPath) {
  if (dbPath !== ':memory:') {
    fs.mkdirSync(path.dirname(dbPath), { recursive: true });
  }
  const db = new DatabaseSync(dbPath);
  db.exec('PRAGMA journal_mode = WAL;');
  db.exec('PRAGMA foreign_keys = ON;');

  db.exec(`
    CREATE TABLE IF NOT EXISTS users (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      username TEXT NOT NULL UNIQUE,
      password_hash TEXT NOT NULL,
      nickname TEXT NOT NULL,
      bio TEXT NOT NULL DEFAULT '慢慢来，保持节奏就是胜利',
      avatar_color_hex INTEGER NOT NULL DEFAULT 4294077771,
      avatar_url TEXT,
      created_at INTEGER NOT NULL
    );

    CREATE TABLE IF NOT EXISTS checkins (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      user_id INTEGER NOT NULL,
      date TEXT NOT NULL,
      mood TEXT NOT NULL DEFAULT '元气满满',
      note TEXT NOT NULL DEFAULT '',
      habits_summary TEXT NOT NULL DEFAULT '',
      water_cups INTEGER NOT NULL DEFAULT 0,
      workout_minutes INTEGER NOT NULL DEFAULT 0,
      created_at INTEGER NOT NULL,
      UNIQUE(user_id, date),
      FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
    );

    CREATE TABLE IF NOT EXISTS posts (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      user_id INTEGER NOT NULL,
      content TEXT NOT NULL DEFAULT '',
      image_url TEXT,
      workout_tag TEXT,
      checkin_streak INTEGER NOT NULL DEFAULT 0,
      created_at INTEGER NOT NULL,
      FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
    );

    CREATE TABLE IF NOT EXISTS post_likes (
      post_id INTEGER NOT NULL,
      user_id INTEGER NOT NULL,
      created_at INTEGER NOT NULL,
      PRIMARY KEY (post_id, user_id),
      FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE,
      FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
    );

    CREATE TABLE IF NOT EXISTS post_saves (
      post_id INTEGER NOT NULL,
      user_id INTEGER NOT NULL,
      created_at INTEGER NOT NULL,
      PRIMARY KEY (post_id, user_id),
      FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE,
      FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
    );

    CREATE TABLE IF NOT EXISTS comments (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      post_id INTEGER NOT NULL,
      user_id INTEGER NOT NULL,
      content TEXT NOT NULL,
      created_at INTEGER NOT NULL,
      FOREIGN KEY (post_id) REFERENCES posts(id) ON DELETE CASCADE,
      FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
    );

    CREATE INDEX IF NOT EXISTS idx_posts_created ON posts(created_at DESC);
    CREATE INDEX IF NOT EXISTS idx_comments_post ON comments(post_id, created_at ASC);
    CREATE INDEX IF NOT EXISTS idx_checkins_user_date ON checkins(user_id, date DESC);
  `);

  seedInitialCommunity(db);
  return db;
}

function formatIsoDate(date) {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

function seedInitialCommunity(db) {
  const row = db.prepare('SELECT COUNT(*) AS cnt FROM users').get();
  if (row.cnt > 0) return;

  const now = Date.now();
  const hour = 3600 * 1000;
  const insertUser = db.prepare(
    'INSERT INTO users (username, password_hash, nickname, bio, avatar_color_hex, created_at) VALUES (?, ?, ?, ?, ?, ?)'
  );
  const demoPass = hashPassword('din123456');

  const u1 = insertUser.run('ayou', demoPass, '阿柚在慢跑', '坚持慢跑与弹性打卡第 6 周', 0xfff26d4b, now - 40 * hour).lastInsertRowid;
  const u2 = insertUser.run('chenyu', demoPass, '陈屿 · 居家拉伸', '久坐程序员的自救计划', 0xff2f9e77, now - 35 * hour).lastInsertRowid;
  const u3 = insertUser.run('xiaoman', demoPass, '小满喝水打卡', '喝满八杯水，早睡不焦虑', 0xff3a9bdc, now - 30 * hour).lastInsertRowid;

  const insertCheckin = db.prepare(
    'INSERT INTO checkins (user_id, date, mood, note, habits_summary, water_cups, workout_minutes, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)'
  );
  const today = new Date();
  for (let i = 0; i < 5; i++) {
    const dt = new Date(today.getTime() - i * 24 * hour);
    const iso = formatIsoDate(dt);
    insertCheckin.run(u1, iso, '元气满满', '今天也轻松完成了 5 公里慢跑', '饮水达标 · 慢跑30分', 8, 30, now - i * 24 * hour);
    if (i < 4) {
      insertCheckin.run(u2, iso, '稳步推进', '下班后拉伸肩颈太舒服了', '舒缓拉伸20分', 7, 20, now - i * 24 * hour);
    }
    if (i < 3) {
      insertCheckin.run(u3, iso, '轻度恢复', '按时喝水+早睡', '喝满8杯水', 8, 15, now - i * 24 * hour);
    }
  }

  const insertPost = db.prepare(
    'INSERT INTO posts (user_id, content, image_url, workout_tag, checkin_streak, created_at) VALUES (?, ?, NULL, ?, ?, ?)'
  );
  const p1 = insertPost.run(
    u1,
    '欢迎来到 DIN 动印多人云端社区！今天是连续打卡第 5 天，哪怕只抽空做 10 分钟拉伸，只要迈出这一步就已经很棒啦 ✨',
    '✅ 连续打卡 5 天 · 30 分钟轻松慢跑',
    5,
    now - 3 * hour
  ).lastInsertRowid;

  const p2 = insertPost.run(
    u2,
    '加完班差点直接躺平，还好打开动印跟着做了 15 分钟唤醒 HIIT + 拉伸，整个人瞬间轻盈了！大家今天都打卡了吗？',
    '🔥 15 分钟唤醒燃脂 HIIT · 158 千卡',
    4,
    now - 7 * hour
  ).lastInsertRowid;

  const p3 = insertPost.run(
    u3,
    '今天连续第三天喝够 8 杯水，皮肤和精神状态真的肉眼可见变好。评论区互道一声加油呀 💧',
    '💧 连续打卡 3 天 · 饮水 8/8 杯',
    3,
    now - 16 * hour
  ).lastInsertRowid;

  const insertLike = db.prepare('INSERT INTO post_likes (post_id, user_id, created_at) VALUES (?, ?, ?)');
  insertLike.run(p1, u2, now - 2 * hour);
  insertLike.run(p1, u3, now - 1 * hour);
  insertLike.run(p2, u1, now - 5 * hour);
  insertLike.run(p3, u1, now - 10 * hour);
  insertLike.run(p3, u2, now - 9 * hour);

  const insertComment = db.prepare(
    'INSERT INTO comments (post_id, user_id, content, created_at) VALUES (?, ?, ?, ?)'
  );
  insertComment.run(p1, u2, '报到报到！云端社区太有氛围了，一起慢慢坚持 💪', now - 2 * hour);
  insertComment.run(p1, u3, '连续 5 天太棒啦，互相监督冲冲冲！', now - 90 * 60 * 1000);
  insertComment.run(p2, u1, '下班还能动起来真的超自律，早点休息～', now - 4 * hour);
}

/**
 * 计算用户从今天（或昨天）往前连续打卡的天数
 */
function calculateStreakDays(db, userId, referenceDate = new Date()) {
  const rows = db
    .prepare('SELECT date FROM checkins WHERE user_id = ? ORDER BY date DESC')
    .all(userId);
  if (rows.length === 0) return 0;

  const dateSet = new Set(rows.map((r) => r.date));
  const todayStr = formatIsoDate(referenceDate);
  const yesterdayStr = formatIsoDate(new Date(referenceDate.getTime() - 86400_000));

  let cursorDate;
  if (dateSet.has(todayStr)) {
    cursorDate = new Date(referenceDate.getTime());
  } else if (dateSet.has(yesterdayStr)) {
    cursorDate = new Date(referenceDate.getTime() - 86400_000);
  } else {
    return 0;
  }

  let streak = 0;
  while (dateSet.has(formatIsoDate(cursorDate))) {
    streak++;
    cursorDate = new Date(cursorDate.getTime() - 86400_000);
  }
  return streak;
}

module.exports = {
  initDatabase,
  calculateStreakDays,
  formatIsoDate
};
