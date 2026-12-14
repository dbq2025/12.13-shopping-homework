SET NAMES utf8mb4;
START TRANSACTION;
-- 使用 M1 的无登录凭据示例用户。历史成交仅用于统计，不修改现有库存。
SET @buyer=(SELECT id FROM sys_user WHERE email='demo@example.invalid' AND role='USER');
CREATE TEMPORARY TABLE demo_line AS
SELECT d.no,d.paid,d.qty,s.id sku_id,p.name product_name,c.id category_id,c.name category_name,
       s.color,s.model,s.price
FROM (
 SELECT 'DEMO-202501' no,'2025-01-15 12:00:00' paid,3 pid,2 qty
 UNION ALL SELECT 'DEMO-202509','2025-09-01 12:00:00',4,1
 UNION ALL SELECT 'DEMO-202603','2026-03-10 12:00:00',5,2
 UNION ALL SELECT 'DEMO-202603','2026-03-10 12:00:00',9,1
 UNION ALL SELECT 'DEMO-202603','2026-03-10 12:00:00',6,3
 UNION ALL SELECT 'DEMO-202609','2026-09-01 12:00:00',6,1
) d JOIN product p ON p.id=d.pid JOIN product_category c ON c.id=p.category_id
JOIN product_sku s ON s.id=(SELECT MIN(id) FROM product_sku WHERE product_id=p.id);
INSERT INTO mall_order(order_no,user_id,request_id,amount,status,receiver,phone,address,created_at,paid_at,shipped_at,completed_at)
SELECT no,@buyer,UUID(),SUM(price*qty),'COMPLETED','演示用户','00000000000','示例校区',
 DATE_SUB(paid,INTERVAL 1 MINUTE),paid,DATE_ADD(paid,INTERVAL 1 DAY),DATE_ADD(paid,INTERVAL 2 DAY)
FROM demo_line WHERE NOT EXISTS(SELECT 1 FROM mall_order WHERE order_no=no) GROUP BY no,paid;
INSERT INTO order_item(order_id,sku_id,product_name,category_id,category_name,color,model,unit_price,quantity)
SELECT o.id,d.sku_id,d.product_name,d.category_id,d.category_name,d.color,d.model,d.price,d.qty
FROM demo_line d JOIN mall_order o ON o.order_no=d.no AND o.user_id=@buyer
WHERE NOT EXISTS(SELECT 1 FROM order_item i WHERE i.order_id=o.id);
DROP TEMPORARY TABLE demo_line;
INSERT INTO product(category_id,name,description,cover,images,recommended,status)
SELECT category_id,'并发测试耳机','专供单库存并发验证',cover,images,0,'ON_SALE' FROM product
WHERE id=5 AND NOT EXISTS(SELECT 1 FROM product WHERE name='并发测试耳机');
INSERT INTO product_sku(product_id,color,model,price,stock)
SELECT id,'白色','并发专用',19.90,1 FROM product p WHERE name='并发测试耳机'
 AND NOT EXISTS(SELECT 1 FROM product_sku WHERE product_id=p.id);
COMMIT;
