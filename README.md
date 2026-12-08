# DIN · 动印（v2.0 全新升级版）

> 一款面向国内安卓用户、**温暖清新、零压迫感、能让人真正坚持下去**的本地优先健身与轻打卡社区 App。  
> 使用 **Kotlin 2.0 + Jetpack Compose + Material 3 + Room + DataStore** 从零重构，彻底移除 Google Play Services / Firebase / YouTube 依赖，离线秒开。

---

## 核心特性

### 1. 今日看板：3 秒零摩擦记录 + 弹性防弃坑机制
- **弹性周目标 + 安心休息日**：按「每周运动 N 天」（默认 4 天）衡量节奏，而非苛刻的每日连胜；累的时候一键开启「今日安心休息日」，呵护长期心态不因断签弃坑。
- **7 天日期切换条**：随时回看或补录近 7 天状态，带运动/休息日圆点标记。
- **零摩擦 2×2 健康卡片**：
  - 💧 **饮水**：首页直接点击 `+1 杯` / `-`，带进度条与触觉反馈。
  - ⚖️ **体重**：底部轻弹窗滑动步进记录，自动计算较上次变化与 BMI。
  - 💤 **睡眠**：入睡/起床时间跨午夜自动计算时长，并给出温和恢复建议。
  - 📏 **腰围**：持续记录体围变化，不唯体重论。
- **按日期永久留存历史**：数据库以 `yyyy-MM-dd` 为主键存储每日日志，天然每日归零且历史数据永不丢失。

### 2. 训练与沉浸跟练计时（零 YouTube 依赖）
- 内置 **10 套精选本土化中文课程**（涵盖燃脂、力量、有氧、舒缓拉伸），参考公共领域动作库结构，自带热身提示、安全注意事项与分节步骤。
- **沉浸式圆形倒计时跟练**：实时节拍与动作/呼吸要领引导、支持暂停与切节、自动保存训练记录。
- **手动补录**：户外跑步、打球、骑行随时补录。
- **练完一键晒打卡**：结束训练后直接弹出「一键发打卡到社区」，自动挂载本次训练成就标签。

### 3. 轻打卡社区（互相鼓励的坚持闭环）
- **广场 / 我的收藏 / 我的发布** 一键切换。
- 支持发文字 + **系统相册选图**（采用 Android 官方 Photo Picker，**无需敏感存储权限**，图片安全持久化至应用私有目录）+ 挂载专属打卡徽章。
- **完整互动体验**：动效点赞、书签收藏、作者删帖（二次确认）、以及**完整评论弹窗**（浏览、发布、删除评论）。

### 4. 我的与数据趋势中心
- **原生 Compose 柔和趋势图**：体重/腰围平滑渐变折线图、7 天睡眠与饮水圆角柱状图。
- **个人资料与弹性目标**：自定义头像、昵称、个性签名、身高、目标体重、每周训练天数与每日饮水目标。
- **数据自主权与国内合规**：内置首次启动隐私协议提示、支持一键导出本地 **JSON 全量备份** 分享保存。

---

## 技术架构

```text
app/src/main/java/com/din/fitness/
├── DinApplication.kt            # 轻量级依赖容器 (AppContainer) + 首次启动预置数据
├── MainActivity.kt              # Edge-to-Edge Compose 容器 + 首次隐私弹窗
├── data/
│   ├── catalog/                 # 10 套本土化离线健身课程库
│   ├── local/                   # Room 数据库 (DailyLog / WorkoutRecord / CommunityPost / Comment / UserProfile) + 图片持久化
│   ├── preferences/             # Jetpack DataStore 偏好存储
│   ├── repository/              # Repository 接口抽象层（本地优先，预留国内 HTTP/云端同步扩展位）
│   └── seed/                    # 温暖的首次体验演示数据
├── domain/
│   └── FitnessAnalytics.kt      # 弹性周目标、连续达标周、睡眠评估、BMI 等纯业务引擎（附单元测试）
└── ui/
    ├── theme/                   # 温暖清新极简风 Material 3 色彩与排版系统
    ├── components/              # 进度环、平滑折线图、圆角柱状图、隐私弹窗等通用组件
    ├── navigation/              # Navigation Compose 四大 Tab 与子页面路由
    ├── today/                   # 「今日」看板
    ├── workout/                 # 「训练」列表、课程详情、沉浸计时器
    ├── community/               # 「社区」广场、评论弹窗、发布动态
    └── profile/                 # 「我的」个人中心与「健康趋势分析」
```

---

## 本地构建与运行

环境要求：**JDK 17+**、**Android SDK 35**。

```bash
# 运行单元测试
./gradlew testDebugUnitTest

# 编译调试版 APK
./gradlew assembleDebug
```

编译产物位于：`app/build/outputs/apk/debug/app-debug.apk`。

---

## 后续接入国内云端后端说明

项目在 `data/repository/` 中已对 `HealthRepository`、`WorkoutRepository`、`CommunityRepository`、`ProfileRepository` 做了完整接口抽象。未来若需上线多人实时云同步，只需新增基于 Retrofit/Ktor 的云端实现（可对接阿里云、腾讯云或自建 Spring Boot / Go 服务），无需修改任何 Jetpack Compose 页面代码。

## License

MIT License
