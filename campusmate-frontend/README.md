# CampusMate 前端

本地验证环境为 Node.js 22.23.5、npm 10.9.9、JDK 17 和 MySQL 8。先按[后端说明](../campusmate-backend/README.md)导入数据库并启动后端。在本目录打开另一个 PowerShell 终端。

```powershell
npm.cmd ci
npm.cmd run dev
```

打开终端显示的本地地址，通常为 [http://localhost:5173](http://localhost:5173)。Vite 把 /api 请求转发到 http://127.0.0.1:8080。后端使用其他端口时，可先设置环境变量 CAMPUS_API 为对应的完整地址。活动时间按浏览器本地时区输入和显示。

使用 `npm.cmd run build` 做类型检查并生成 dist。执行 `npm.cmd run preview` 可预览构建结果。正式部署时需将 /api 转发到后端。

## 两个账号走一遍组队流程

1. 在普通窗口注册发起人账号，在隐私窗口注册参与者账号。新库只有分类和兴趣字典，第一次进入时没有活动。
2. 发起人点击「发布招募」，选运动搭子，填写未来时间，选择审核加入并发布。
3. 参与者在「搭子广场」搜索活动标题，打开详情后点击「申请加入」。
4. 发起人从「我的搭子 → 我发布的」重新进入详情，点击「同意」。
5. 参与者从「我的搭子 → 我申请的」查看已加入状态，可在开始前退出。两端重新打开详情获取最新状态。
6. 从顶部人像图标进入个人中心。保存兴趣后返回首页，查看按共同兴趣和开始时间排序的推荐。

[登录页](../docs/screenshots/login.png) · [电脑首页](../docs/screenshots/desktop.png) · [手机首页](../docs/screenshots/phone.png)

截图来自本地测试库，账号与活动均为演示数据。
