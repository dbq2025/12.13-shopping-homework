-- MySQL 8。默认只预览。需在同一连接先设置 @e2_action 为 apply 或 rollback。
SET NAMES utf8mb4;
SET @e2_rows = '[
[1,1,"校园耳机 S1","校园系列 · 耳机","演示参数。蓝牙版本：5.0。续航：约16小时。适用场景：通勤。"],
[2,2,"校园键盘 S2","校园系列 · 键盘","演示参数。连接方式：有线。按键：薄膜。适用场景：办公。"],
[3,3,"校园鼠标 S3","校园系列 · 鼠标","演示参数。支持静音。蓝牙版本：5.2。DPI：1200。适用场景：办公。"],
[4,4,"校园显示器 S4","校园系列 · 显示器","演示参数。尺寸：21英寸。分辨率：1920×1080。刷新率：60Hz。适用场景：学习。"],
[5,1,"校园耳机 S5","校园系列 · 耳机","演示参数。支持主动降噪。蓝牙版本：5.3。续航：约30小时。适用场景：学习、通勤。"],
[6,2,"校园键盘 S6","校园系列 · 键盘","演示参数。支持静音。连接方式：有线。按键：薄膜。适用场景：学习、办公。"],
[7,3,"校园鼠标 S7","校园系列 · 鼠标","演示参数。连接方式：有线。DPI：3200。适用场景：游戏。"],
[8,4,"校园显示器 S8","校园系列 · 显示器","演示参数。尺寸：24英寸。分辨率：1920×1080。刷新率：75Hz。适用场景：办公。"],
[9,1,"校园耳机 S9","校园系列 · 耳机","演示参数。蓝牙版本：5.2。续航：约40小时。适用场景：通勤、办公。"],
[10,2,"校园键盘 S10","校园系列 · 键盘","演示参数。连接方式：有线。按键：红轴。适用场景：游戏。"],
[11,3,"校园鼠标 S11","校园系列 · 鼠标","演示参数。支持静音。蓝牙版本：5.2。DPI：1600。适用场景：学习、办公。"],
[12,4,"校园显示器 S12","校园系列 · 显示器","演示参数。尺寸：24英寸。分辨率：1920×1080。刷新率：144Hz。适用场景：游戏。"],
[13,1,"校园耳机 S13","校园系列 · 耳机","演示参数。支持主动降噪。蓝牙版本：5.4。续航：约35小时。适用场景：学习、办公。"],
[14,2,"校园键盘 S14","校园系列 · 键盘","演示参数。支持静音。蓝牙版本：5.3。按键：剪刀脚。适用场景：办公。"],
[15,3,"校园鼠标 S15","校园系列 · 鼠标","演示参数。连接方式：有线。DPI：6400。适用场景：游戏。"],
[16,4,"校园显示器 S16","校园系列 · 显示器","演示参数。尺寸：27英寸。分辨率：2560×1440。刷新率：75Hz。适用场景：办公、学习。"],
[17,1,"校园耳机 S17","校园系列 · 耳机","演示参数。蓝牙版本：5.2。续航：约22小时。适用场景：游戏。"],
[18,2,"校园键盘 S18","校园系列 · 键盘","演示参数。蓝牙版本：5.3。按键：茶轴。适用场景：游戏、办公。"],
[19,3,"校园鼠标 S19","校园系列 · 鼠标","演示参数。支持静音。蓝牙版本：5.2。DPI：2400。适用场景：办公。"],
[20,4,"校园显示器 S20","校园系列 · 显示器","演示参数。尺寸：27英寸。分辨率：2560×1440。刷新率：165Hz。适用场景：游戏。"],
[21,1,"校园耳机 S21","校园系列 · 耳机","演示参数。支持主动降噪。蓝牙版本：5.4。续航：约50小时。适用场景：通勤。"],
[22,2,"校园键盘 S22","校园系列 · 键盘","演示参数。支持静音。蓝牙版本：5.3。按键：静音红轴。适用场景：学习、游戏。"],
[23,3,"校园鼠标 S23","校园系列 · 鼠标","演示参数。连接方式：有线。DPI：12800。适用场景：游戏。"],
[24,4,"校园显示器 S24","校园系列 · 显示器","演示参数。尺寸：32英寸。分辨率：3840×2160。刷新率：60Hz。适用场景：办公。"]
]';
SET @e2_apply = @e2_action = 'apply';
START TRANSACTION;
SELECT p.id,p.name,p.description,IF(@e2_action='rollback',d.original,d.demo) AS proposed FROM product p JOIN JSON_TABLE(@e2_rows, '$[*]' COLUMNS(
  pid INT PATH '$[0]', cid INT PATH '$[1]', title VARCHAR(64) PATH '$[2]',
  original VARCHAR(64) PATH '$[3]', demo VARCHAR(500) PATH '$[4]'
)) d ON p.id=d.pid AND p.category_id=d.cid AND BINARY p.name=BINARY d.title
WHERE p.deleted=0
  AND BINARY p.description=BINARY IF(@e2_action='rollback',d.demo,d.original);
UPDATE product p JOIN JSON_TABLE(@e2_rows, '$[*]' COLUMNS(
  pid INT PATH '$[0]', cid INT PATH '$[1]', title VARCHAR(64) PATH '$[2]',
  original VARCHAR(64) PATH '$[3]', demo VARCHAR(500) PATH '$[4]'
)) d ON p.id=d.pid AND p.category_id=d.cid AND BINARY p.name=BINARY d.title
SET p.description=IF(@e2_apply,d.demo,d.original)
WHERE @e2_action IN ('apply','rollback') AND p.deleted=0
  AND BINARY p.description=BINARY IF(@e2_action='rollback',d.demo,d.original);
SELECT ROW_COUNT() AS changed;
COMMIT;
SET @e2_action=NULL, @e2_apply=NULL, @e2_rows=NULL;
