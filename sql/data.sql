-- 仅初始化公共字典。账号由注册流程创建，不预置公共管理员密码。
SET NAMES utf8mb4;
START TRANSACTION;
INSERT INTO activity_category (name, sort_order) VALUES
    ('学习搭子', 10), ('运动搭子', 20), ('干饭搭子', 30),
    ('游戏搭子', 40), ('兴趣搭子', 50), ('出行搭子', 60),
    ('竞赛搭子', 70), ('娱乐搭子', 80), ('其他搭子', 90)
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO interest_tag (name) VALUES
    ('自习'), ('考研'), ('英语口语'), ('编程'), ('数学建模'),
    ('羽毛球'), ('篮球'), ('乒乓球'), ('跑步'), ('健身'),
    ('食堂探店'), ('火锅'), ('咖啡'), ('桌游'), ('电竞'),
    ('摄影'), ('绘画'), ('音乐'), ('阅读'), ('电影'),
    ('骑行'), ('徒步'), ('城市漫步'), ('志愿服务')
ON DUPLICATE KEY UPDATE id = id;
COMMIT;
