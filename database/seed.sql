SET NAMES utf8mb4;
-- 脱敏示例，仅用于后台筛选。随机密码已丢弃，演示登录请自行注册。
START TRANSACTION;
INSERT INTO sys_user (email, password_hash, role, status)
VALUES ('demo@example.invalid', '$2b$12$jI/f1TKpOwZgPr3IpzSrYu4CKRaneTxGQI25qp.CnlwkG6BjuBf.6', 'USER', 'DISABLED');
INSERT INTO user_profile (user_id, nickname) VALUES (LAST_INSERT_ID(), '示例用户');
COMMIT;
