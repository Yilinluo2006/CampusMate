# CampusMate 数据库设计

## 初始化

使用 MySQL 8.0.16 或更高的 8.0 版本，以便执行 CHECK 约束。用 MySQL 客户端连接开发实例，在项目根目录下依次执行以下命令。已有同名数据库时先选择其他空库，不要覆盖原数据。

```sql
CREATE DATABASE campusmate CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE campusmate;
SOURCE sql/schema.sql
SOURCE sql/data.sql
SHOW TABLES;
```

[建表脚本](../../sql/schema.sql) 只在空库中执行一次，共 15 张表。MySQL 的 DDL 会隐式提交，执行失败时先检查已创建的表。[基础数据](../../sql/data.sql) 可重复导入，提供 9 个分类、24 个标签，不重置已有同名项。没有默认账号。应用的每个数据库连接都应使用 UTC，界面按校园时区转换。每周空闲时间以校园当地日历为准，采用左闭右开区间。

## 表关系

```mermaid
erDiagram
    sys_user ||--o| user_profile : "填写"
    sys_user ||--o{ user_availability : "设置"
    sys_user ||--o{ user_tag : "偏好"
    interest_tag ||--o{ user_tag : "关联"
    sys_user ||--o{ activity : "发布"
    activity_category ||--o{ activity : "分类"
    activity ||--o{ activity_tag : "标注"
    interest_tag ||--o{ activity_tag : "关联"
    activity ||--o{ activity_application : "收到"
    sys_user ||--o{ activity_application : "申请"
    activity_application ||--o| activity_member : "入组"
    activity ||--o{ activity_favorite : "被收藏"
    sys_user ||--o{ activity_favorite : "收藏"
    activity ||--o{ activity_comment : "评论区"
    sys_user ||--o{ activity_comment : "评论"
    activity ||--o{ activity_review : "互评"
    sys_user ||--o{ activity_review : "评价或被评价"
    sys_user ||--o{ sys_message : "收件"
    activity o|--o{ sys_message : "触发"
    activity ||--o{ sys_report : "被举报"
    sys_user ||--o{ sys_report : "提交"
    sys_user o|--o{ sys_report : "处理"
```

## 业务与查询规则

| 场景 | 存储与查询 |
| --- | --- |
| 用户主页 | 只返回昵称、头像、简介及公开标签。密码散列、空闲时段、私有偏好不进入他人的响应对象。 |
| 活动广场 | 按发布状态、分类、开始时间过滤，使用开始时间和主键稳定分页。取消和下架优先，其余依次判断结束、开始、报名截止、满员、招募中。 |
| 推荐 | 排除自己的活动、已加入及不可报名项。标签交集与可用时间分别计算，时段覆盖用 EXISTS 判断，避免连接多条时段后重复计分。 |
| 个人中心 | 每个用户在同一活动只有一条申请。撤销或退出后再次报名时更新原记录。成员表只统计 left_at 为空的行，发起人不占名额。首版不保留每次重报的历史。 |
| 评论与评价 | 评论可以隐藏。评价表约束评分范围、禁止自评和重复评价。服务层还要确认活动正常结束，双方均为发起人或未退出成员。 |
| 审核与通知 | 管理员处理举报时写入处理人、时间和理由。成立时下架活动并通知相关用户。普通用户只允许读取自己的消息。 |

## 报名与名额事务

所有改变成员或状态的操作统一按活动、申请、成员顺序加锁，避免交叉等待。服务层从已验证的登录身份获取操作者 ID，禁止信任客户端传入的审核人身份。

1. 在同一个事务内按主键锁定活动和申请，校验发布者权限、申请归属、待审核状态及申请人不是发起人。直接加入由申请人本人触发，必须另验 DIRECT 模式。
2. 审核模式执行以下条件更新，参数依次为活动 ID 和当前用户 ID。受影响行数必须为 1，否则回滚。直接加入也需检查名额、状态和截止时间。
3. 将对应申请从 PENDING 更新为 APPROVED，确认只更新一行。新增成员或恢复已退出成员，写入站内通知。任一步失败均抛出异常并回滚。
4. 退出时仅允许首次更新有效成员，写入退出时间，将申请改为 LEFT 并扣减人数。截止后即使有空位也不恢复招募。取消活动时同步关闭待审核申请并通知成员。

```sql
UPDATE activity
SET joined_count = joined_count + 1
WHERE id = ? AND owner_id = ? AND join_mode = 'REVIEW'
  AND status = 'PUBLISHED' AND signup_deadline > UTC_TIMESTAMP()
  AND joined_count < capacity;
```

以下核对查询应返回零行。人数上限由 CHECK 保证，跨表计数一致性由业务事务保证。

```sql
SELECT a.id, a.joined_count, COUNT(m.user_id) AS actual_count
FROM activity a LEFT JOIN activity_member m
  ON m.activity_id = a.id AND m.left_at IS NULL
GROUP BY a.id, a.joined_count
HAVING a.joined_count <> COUNT(m.user_id);
```

## 验证范围

已在隔离的 MySQL 8.0.45 实例执行建表并连续两次导入基础数据。重复申请、重复入组、超额人数、无效活动时间和自评均被拒绝。两个独立连接同时条件更新最后一个名额，最终一名成员、一条待审核申请。故意插入没有对应申请的成员时触发外键错误，客户端断开后未提交事务自动回滚。

这些检查只覆盖数据库行为。后端接入后需另测事务异常传播、权限、直接加入、退出重报和取消通知。
