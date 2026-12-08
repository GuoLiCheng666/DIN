'use strict';

const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const { initDatabase } = require('../src/db');
const { createServer } = require('../src/app');

// 最小合法 1x1 PNG Base64，用于验证图片上传魔数校验与静态访问
const TINY_PNG_BASE64 =
  'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=';

test('DIN multiplayer community & check-in API end-to-end flow', async (t) => {
  const tmpDir = fs.mkdtempSync(path.join(os.tmpdir(), 'din-server-test-'));
  const db = initDatabase(':memory:');
  const server = createServer({ db, uploadDir: tmpDir });

  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  const { port } = server.address();
  const baseUrl = `http://127.0.0.1:${port}`;

  t.after(() => {
    server.close();
    fs.rmSync(tmpDir, { recursive: true, force: true });
  });

  async function api(method, route, { token, body } = {}) {
    const headers = { 'Content-Type': 'application/json' };
    if (token) headers.Authorization = `Bearer ${token}`;
    const res = await fetch(`${baseUrl}${route}`, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined
    });
    const json = await res.json();
    return { status: res.status, data: json };
  }

  // 1. 健康检查
  const health = await api('GET', '/api/v1/health');
  assert.equal(health.status, 200);
  assert.equal(health.data.status, 'ok');
  assert.ok(health.data.posts >= 3);

  // 2. 两位用户注册并验证重复注册拦截
  const regA = await api('POST', '/api/v1/auth/register', {
    body: { username: 'alice_fit', password: 'password123', nickname: '爱丽丝' }
  });
  assert.equal(regA.status, 201);
  assert.ok(regA.data.token);
  const tokenA = regA.data.token;

  const dupReg = await api('POST', '/api/v1/auth/register', {
    body: { username: 'alice_fit', password: 'password123', nickname: '重复' }
  });
  assert.equal(dupReg.status, 409);

  const regB = await api('POST', '/api/v1/auth/register', {
    body: { username: 'bob_run', password: 'password123', nickname: '鲍勃慢跑' }
  });
  assert.equal(regB.status, 201);
  const tokenB = regB.data.token;

  // 3. 登录校验
  const badLogin = await api('POST', '/api/v1/auth/login', {
    body: { username: 'alice_fit', password: 'wrongpassword' }
  });
  assert.equal(badLogin.status, 401);

  const okLogin = await api('POST', '/api/v1/auth/login', {
    body: { username: 'alice_fit', password: 'password123' }
  });
  assert.equal(okLogin.status, 200);

  // 4. 连续两天云端打卡 & 连续天数计算
  const today = new Date();
  const yesterday = new Date(today.getTime() - 86400_000);
  const fmt = (d) =>
    `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;

  const c1 = await api('POST', '/api/v1/checkins', {
    token: tokenA,
    body: { date: fmt(yesterday), mood: '稳步推进', note: '昨晚瑜伽20分', waterCups: 8, workoutMinutes: 20 }
  });
  assert.equal(c1.status, 200);
  assert.equal(c1.data.streakDays, 1);

  const c2 = await api('POST', '/api/v1/checkins', {
    token: tokenA,
    body: { date: fmt(today), mood: '元气满满', note: '今天慢跑30分', waterCups: 6, workoutMinutes: 30 }
  });
  assert.equal(c2.status, 200);
  assert.equal(c2.data.streakDays, 2);
  assert.equal(c2.data.totalDays, 2);

  // 5. 图片上传 + 发布带图打卡动态
  const createdPost = await api('POST', '/api/v1/posts', {
    token: tokenA,
    body: {
      content: '今天完成了连续第二天云端打卡！',
      workoutTag: '✅ 连续打卡 2 天 · 30 分钟慢跑',
      imageBase64: `data:image/png;base64,${TINY_PNG_BASE64}`
    }
  });
  assert.equal(createdPost.status, 201);
  assert.ok(createdPost.data.imageUrl.startsWith('/uploads/'));

  const imgRes = await fetch(`${baseUrl}${createdPost.data.imageUrl}`);
  assert.equal(imgRes.status, 200);
  assert.equal(imgRes.headers.get('content-type'), 'image/png');

  const postId = createdPost.data.id;

  // 6. 用户 B 点赞、收藏、评论用户 A 的帖子
  const likeB = await api('POST', `/api/v1/posts/${postId}/like`, { token: tokenB });
  assert.equal(likeB.status, 200);
  assert.equal(likeB.data.isLiked, true);
  assert.equal(likeB.data.likeCount, 1);

  const saveB = await api('POST', `/api/v1/posts/${postId}/save`, { token: tokenB });
  assert.equal(saveB.status, 200);
  assert.equal(saveB.data.isSaved, true);

  const commentB = await api('POST', `/api/v1/posts/${postId}/comments`, {
    token: tokenB,
    body: { content: '太棒啦，明天继续一起加油！' }
  });
  assert.equal(commentB.status, 201);

  // 7. 权限校验：用户 B 不能删除用户 A 的帖子
  const forbiddenDel = await api('DELETE', `/api/v1/posts/${postId}`, { token: tokenB });
  assert.equal(forbiddenDel.status, 403);

  // 8. 校验用户 B 在“我的收藏”筛选中能看到该帖子及评论
  const savedFeed = await api('GET', '/api/v1/posts?filter=saved', { token: tokenB });
  assert.equal(savedFeed.status, 200);
  assert.equal(savedFeed.data.posts.length, 1);
  assert.equal(savedFeed.data.posts[0].comments.length, 1);
  assert.equal(savedFeed.data.posts[0].likeCount, 1);

  // 9. 本周打卡伙伴榜
  const lb = await api('GET', '/api/v1/leaderboard/checkins');
  assert.equal(lb.status, 200);
  assert.ok(lb.data.buddies.some((b) => b.nickname === '爱丽丝'));

  // 10. 用户 A 自己可以删除帖子
  const okDel = await api('DELETE', `/api/v1/posts/${postId}`, { token: tokenA });
  assert.equal(okDel.status, 200);
});
