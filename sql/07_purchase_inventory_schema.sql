CREATE TABLE purchase_orders (
                                 id BIGINT PRIMARY KEY AUTO_INCREMENT,
                                 order_code VARCHAR(50) NOT NULL UNIQUE,
                                 supplier_id BIGINT NOT NULL,
                                 status TINYINT NOT NULL DEFAULT 0
                                     COMMENT '0-草稿, 1-待审核, 2-已审核通过, 3-已入库, 4-已取消'
                                     CHECK (status IN (0, 1, 2, 3, 4)),
                                 remark VARCHAR(255),
                                 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
                                     ON UPDATE CURRENT_TIMESTAMP,
                                 FOREIGN KEY (supplier_id) REFERENCES suppliers(id)
);

CREATE TABLE purchase_order_items (
                                      id BIGINT PRIMARY KEY AUTO_INCREMENT,
                                      order_id BIGINT NOT NULL,
                                      product_id BIGINT NOT NULL,
                                      product_name VARCHAR(100) NOT NULL,
                                      unit VARCHAR(20) NOT NULL,
                                      quantity DECIMAL(12,3) NOT NULL CHECK (quantity > 0),
                                      unit_price DECIMAL(12,2) NOT NULL CHECK (unit_price >= 0),
                                      FOREIGN KEY (order_id) REFERENCES purchase_orders(id),
                                      FOREIGN KEY (product_id) REFERENCES products(id),
                                      UNIQUE (order_id, product_id)
);


CREATE TABLE inventory (
                           id BIGINT PRIMARY KEY AUTO_INCREMENT,
                           product_id BIGINT NOT NULL UNIQUE,
                           quantity DECIMAL(12,3) NOT NULL DEFAULT 0
                               CHECK (quantity >= 0),
                           updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
                               ON UPDATE CURRENT_TIMESTAMP,
                           FOREIGN KEY (product_id) REFERENCES products(id)
);

CREATE TABLE purchase_receipts (
                                   id BIGINT PRIMARY KEY AUTO_INCREMENT,
                                   order_id BIGINT NOT NULL UNIQUE,
                                   received_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                   FOREIGN KEY (order_id) REFERENCES purchase_orders(id)
);