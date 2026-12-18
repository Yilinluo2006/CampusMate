# CampusMate 后端

## 本地运行

需要 JDK 17、Maven 3.9 和 MySQL 8.0.16 以上的 8.0 版本。先按[数据库初始化步骤](../docs/database/design.md)在空库导入两份 SQL。应用不会自动执行 DDL。为应用准备仅能读写该库数据的数据库账号，避免使用 root。

在本目录打开 PowerShell 7。以下命令假设 java 和 mvn 已加入 PATH。也可以在 IDEA 中导入 pom.xml，选择 JDK 17，设置相同的环境变量后运行 CampusMateApplication。

```powershell
$env:DB_USER = 'campusmate'
$env:DB_PASSWORD = Read-Host '输入数据库账号的密码' -MaskInput
$env:JWT_SECRET = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
mvn clean verify
java -jar target/campusmate-backend-0.1.0-SNAPSHOT.jar
```

默认数据库为 127.0.0.1 的 3306 端口，库名 campusmate。可分别用 DB_HOST、DB_PORT、DB_NAME 覆盖。应用默认只监听 127.0.0.1 的 8080 端口，可通过 SERVER_PORT 更改。以上命令每次重新生成签名密钥，旧令牌随后失效。需要跨重启使用时，请从私有配置注入固定密钥，不要提交密钥或密码。

## 接口验证

启动后打开 [Knife4j](http://127.0.0.1:8080/doc.html) 或查看 [OpenAPI JSON](http://127.0.0.1:8080/v3/api-docs)。按下表顺序在调试面板执行。使用虚构账号，密码请自行生成。

| 请求 | 参数 | 成功时的 data |
| --- | --- | --- |
| POST /api/auth/register | JSON 字段 username、password、nickname | 用户数字 ID |
| POST /api/auth/login | JSON 字段 username、password | token、userId、username、role |
| GET /api/users/me | Authorization 请求头，值为 Bearer 加一个空格和登录令牌 | id、username、role |

用户名使用 4 至 32 位英文字母、数字或下划线。密码至少 8 个字符且不超过 72 个 UTF-8 字节。昵称最多 48 个字符。注册账号默认为 USER。JWT 有效期两小时，登录后账号如被禁用，原令牌将无法继续访问受保护接口。

响应包含 code、message 和 data。提交空注册表单应返回 400，重复注册返回 409，登录失败或凭证无效返回 401。不要在公开的截图中展示令牌。

## 测试范围

mvn test 运行 JWT 单元测试，不依赖数据库。真实注册、登录、重复注册及账号禁用需要在独立测试库中进行接口验证。测试账号会写入所连接的库。

## 我的资料与偏好

以下接口均需登录。GET 查看当前值，PUT 提交整份设置。用户 ID 取自令牌。资料只保存头像地址，未提供图片上传。

| 路径 | PUT 请求体示例 |
| --- | --- |
| /api/users/me/profile | `{"nickname":"小林","avatarUrl":null,"bio":"喜欢运动","preferredArea":"东区"}` |
| /api/users/me/profile/interests | `{"tagIds":[1,6]}` |
| /api/users/me/profile/availability | `{"slots":[{"dayOfWeek":6,"startMinute":840,"endMinute":960}]}` |

兴趣列表返回 id、name 和 chosen。先读取列表再选择实际 ID。时段按校园当地时间填写，周一为 1，周日为 7。示例为周六 14:00 到 16:00。跨午夜的时段按天拆开，不能重叠。传入空数组即可清空兴趣或时段。

仅在应用连接独立测试库且已导入基础数据时，在本目录运行 `./scripts/test-profile.ps1 -Port 8080`。该脚本每次注册两个随机测试账号并保留在测试库中，检查登录、用户隔离、保存、错误输入与清空。

## 活动招募与组队

以下路径均以 `/api/activities` 为前缀，需要登录。名额不包含发起人。时间使用带时区的 ISO 8601 格式，示例中的日期须替换为未来时间，分类与标签 ID 以当前数据库为准。

| 方法与相对路径 | 用法 |
| --- | --- |
| GET /categories | 读取分类 ID 和名称 |
| POST 根路径 | 发布活动，返回活动 ID。默认 REVIEW 需要审核，DIRECT 直接加入 |
| GET 根路径 | 可选 keyword、categoryId、area、page、size。按标题或地点搜索，页码从 1 起，每页最多 100 条。data.records 为当前页，data.total 为总数 |
| GET /{id} | 查看活动、发起人昵称、当前人数、招募状态 state 和本人申请状态 myStatus |
| GET /recommendations | 最多返回 10 个可报名活动，按共同兴趣数 commonTags 降序，再按开始时间升序。无共同兴趣时按时间推荐 |
| POST /{id}/applications | 无请求体，返回 PENDING 或 APPROVED |
| GET /{id}/applications | 仅发起人可查看申请，包含申请人 userId、昵称及状态 |
| PUT /{id}/applications/{uid}?accept=true | 发起人批准指定用户的待审核申请，拒绝时改为 false |
| DELETE /{id}/applications/me | 撤回待审核申请，或在活动开始前退出并释放名额 |

发布示例

```json
{
  "categoryId": 2,
  "title": "周末羽毛球",
  "description": "新手友好，自带球拍",
  "area": "东区",
  "location": "体育馆",
  "signupDeadline": "2030-06-01T12:00:00+08:00",
  "startsAt": "2030-06-01T14:00:00+08:00",
  "endsAt": "2030-06-01T16:00:00+08:00",
  "capacity": 3,
  "joinMode": "REVIEW",
  "tagIds": [6]
}
```

未登录返回 401。非发起人审核返回 403。重复申请、名额不足或重复退出返回 409。待审核申请不占名额，审批冲突时仍保留待审核状态。

仅在独立测试库中运行 `./scripts/test-activity.ps1 -Port 8080`。每次会创建并保留三个测试账号和两条活动，测试两人争抢最后一个名额、退出与重报等场景。

广场查询还支持 scope 参数。all 表示全部活动，created 表示本人发布，applied 表示本人申请过的活动（包括已退出或撤回）。
