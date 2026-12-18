# 搭个伴 · CampusMate

校园搭子匹配平台，帮助学生按兴趣、空闲时间和活动地点寻找伙伴。比如，想在周六下午打羽毛球的同学可以找到尚有名额的活动，申请加入，并收到发起人的审核结果。

## 快速演示

Windows 用户可双击 `Start-Demo.cmd`。本机演示账号、环境要求和截图见[启动与验收说明](docs/demo.md)。

[部署说明](docs/deployment.txt) · [OpenAPI 3.1](docs/api/openapi.json) · 离线接口手册请下载后打开 `docs/api/index.html`。

## 开发状态

后端已支持注册登录、个人资料、兴趣与时段设置、活动发布、广场搜索、组队审核和兴趣推荐。[后端启动与接口验证](campusmate-backend/README.md)包含环境配置和测试步骤。[前端启动与双账号演示](campusmate-frontend/README.md)覆盖发布、申请、审核和退出。

## 技术选型

- 后端采用 Java 17、Spring Boot 3.x 和 MyBatis-Plus，使用 MySQL 8 存储数据。
- 使用 JWT 认证，通过 Knife4j 提供接口文档。
- 前端采用 Vue 3、TypeScript 和 Vite。界面以蓝紫色为主，搭配浅灰背景、白色卡片和留白。

## 开发约定

每次提交聚焦一项可检查的改动，使用中文说明目的。提交前检查暂存区，按改动范围运行测试。开发配置通过环境变量或本地配置文件提供。演示使用虚构数据，避免公开真实联系方式、学号和个人日程。

[查看首版业务流程与验收场景](docs/requirements/core.md)

[数据库设计、表关系与初始化步骤](docs/database/design.md)

![搭个伴首页（演示数据）](docs/screenshots/report/03-home.png)

## 管理后台

管理员登录后，顶部显示「管理后台」。支持查看四项统计、检索普通用户、禁用与启用账号，以及下架和恢复招募。公开仓库没有默认管理员或通用密码。

[本地指定管理员及接口说明](campusmate-backend/README.md#管理后台) · [电脑截图](docs/screenshots/admin.png) · [手机截图](docs/screenshots/admin-phone.png)
