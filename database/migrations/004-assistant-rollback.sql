-- 从仓库根目录使用 mysql 客户端执行，复用相同的商品身份及精确描述检查。
SET @e2_action='rollback';
SOURCE database/migrations/004-assistant.sql
