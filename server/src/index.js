'use strict';

const path = require('node:path');
const { initDatabase } = require('./db');
const { createServer } = require('./app');

const PORT = Number(process.env.PORT || 8080);
const HOST = process.env.HOST || '0.0.0.0';
const DB_PATH = process.env.DB_PATH || path.join(__dirname, '..', 'data', 'din_server.db');
const UPLOAD_DIR = process.env.UPLOAD_DIR || path.join(__dirname, '..', 'uploads');

const db = initDatabase(DB_PATH);
const server = createServer({ db, uploadDir: UPLOAD_DIR });

server.listen(PORT, HOST, () => {
  console.log(`[DIN Server] 多人社区与打卡后端已启动: http://${HOST}:${PORT}`);
  console.log(`[DIN Server] 数据库路径: ${DB_PATH}`);
});
