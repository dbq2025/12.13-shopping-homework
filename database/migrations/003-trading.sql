SET NAMES utf8mb4;
CREATE TABLE IF NOT EXISTS cart_item (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT NOT NULL, sku_id BIGINT NOT NULL,
 quantity INT NOT NULL CHECK(quantity>0), selected BOOLEAN NOT NULL DEFAULT TRUE,
 UNIQUE(user_id,sku_id), FOREIGN KEY(user_id) REFERENCES sys_user(id),
 FOREIGN KEY(sku_id) REFERENCES product_sku(id)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS mall_order (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, order_no VARCHAR(40) NOT NULL UNIQUE,
 user_id BIGINT NOT NULL, request_id CHAR(36) NOT NULL,
 amount DECIMAL(12,2) NOT NULL CHECK(amount>0),
 status ENUM('PENDING_PAYMENT','PENDING_SHIPMENT','SHIPPED','COMPLETED','CANCELLED') NOT NULL,
 receiver VARCHAR(128) NOT NULL, phone VARCHAR(64) NOT NULL, address TEXT NOT NULL,
 created_at DATETIME(6) NOT NULL, paid_at DATETIME(6), shipped_at DATETIME(6),
 completed_at DATETIME(6), cancelled_at DATETIME(6),
 UNIQUE(user_id,request_id), INDEX(user_id,status,created_at), INDEX(status,paid_at),
 FOREIGN KEY(user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS order_item (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, order_id BIGINT NOT NULL, sku_id BIGINT NOT NULL,
 product_name VARCHAR(200) NOT NULL, category_id BIGINT NOT NULL, category_name VARCHAR(80) NOT NULL,
 color VARCHAR(64) NOT NULL, model VARCHAR(64) NOT NULL, unit_price DECIMAL(12,2) NOT NULL,
 quantity INT NOT NULL CHECK(quantity>0), UNIQUE(order_id,sku_id),
 FOREIGN KEY(order_id) REFERENCES mall_order(id), FOREIGN KEY(sku_id) REFERENCES product_sku(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
