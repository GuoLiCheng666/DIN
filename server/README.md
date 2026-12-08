# DIN · 动印 多人社区与打卡后端 (`server/`)

面向国内云服务器（阿里云 / 腾讯云 / 华为云轻量服务器）优化的**零外部依赖**后端服务：
- **运行时**：Node.js 22（直接使用内置 `node:sqlite` WAL 模式与 `node:crypto`，无需装 `node_modules` 或单独装 MySQL）
- **核心能力**：账号注册/登录（scrypt 加盐 + JWT）、每日打卡云同步与连续天数统计、本周打卡伙伴榜、多人社区图文动态（支持 5MB 内图片校验上传）、原子点赞/收藏/评论/权限校验删除。

## 本地快速启动

```bash
cd server
npm start
# 默认监听 http://0.0.0.0:8080
# 健康检查: curl http://127.0.0.1:8080/api/v1/health
```

## 运行自动化接口测试

```bash
cd server
npm test
```

## Docker 一键上线国内云服务器

```bash
cd server
export JWT_SECRET="换成你自己的随机长密钥"
docker compose up -d --build
```

部署后，在手机 App「**我的 → 云端多人社区设置**」中填入你的服务器地址（例如 `http://你的服务器IP:8080` 或配置 HTTPS 后的 `https://api.yourdomain.com`），点击「测试连接」亮绿灯后即可注册账号、多台手机实时同步打卡与社区动态！
