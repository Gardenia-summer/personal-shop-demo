CREATE DATABASE IF NOT EXISTS personal_shop
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE personal_shop;

DROP TABLE IF EXISTS inventory_log;
DROP TABLE IF EXISTS payment_notify_log;
DROP TABLE IF EXISTS payment;
DROP TABLE IF EXISTS order_item;
DROP TABLE IF EXISTS shop_order;
DROP TABLE IF EXISTS user_address;
DROP TABLE IF EXISTS cart_item;
DROP TABLE IF EXISTS product;
DROP TABLE IF EXISTS product_category;
DROP TABLE IF EXISTS `user`;

CREATE TABLE `user`
(
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    username      VARCHAR(50)     NOT NULL COMMENT 'Login username',
    email         VARCHAR(100)    NULL COMMENT 'Email address',
    phone         VARCHAR(20)     NULL COMMENT 'Phone number',
    password_hash VARCHAR(100)    NOT NULL COMMENT 'BCrypt password hash',
    role          VARCHAR(20)     NOT NULL DEFAULT 'USER' COMMENT 'ADMIN or USER',
    status        VARCHAR(20)     NOT NULL DEFAULT 'ENABLE' COMMENT 'ENABLE or DISABLE',
    created_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted       TINYINT         NOT NULL DEFAULT 0 COMMENT '0 active, 1 deleted',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username),
    UNIQUE KEY uk_user_email (email),
    UNIQUE KEY uk_user_phone (phone),
    KEY idx_user_role_status (role, status),
    KEY idx_user_deleted (deleted)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = 'User account table';

CREATE TABLE product_category
(
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    name       VARCHAR(100)    NOT NULL COMMENT 'Category name',
    parent_id  BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT 'Parent category id, 0 means root',
    sort       INT             NOT NULL DEFAULT 0 COMMENT 'Sort weight',
    status     VARCHAR(20)     NOT NULL DEFAULT 'ENABLE' COMMENT 'ENABLE or DISABLE',
    created_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted    TINYINT         NOT NULL DEFAULT 0 COMMENT '0 active, 1 deleted',
    PRIMARY KEY (id),
    KEY idx_category_parent (parent_id),
    KEY idx_category_status_sort (status, sort),
    KEY idx_category_deleted (deleted)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = 'Product category table';

CREATE TABLE product
(
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    name        VARCHAR(150)    NOT NULL COMMENT 'Product name',
    subtitle    VARCHAR(255)    NULL COMMENT 'Product subtitle',
    description TEXT            NULL COMMENT 'Product detail description',
    category_id BIGINT UNSIGNED NOT NULL COMMENT 'Product category id',
    price       DECIMAL(10, 2)  NOT NULL COMMENT 'Sale price',
    stock       INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT 'Current stock',
    cover_image VARCHAR(255)    NULL COMMENT 'Cover image url',
    status      VARCHAR(20)     NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT, ON_SALE or OFF_SALE',
    sort        INT             NOT NULL DEFAULT 0 COMMENT 'Sort weight',
    created_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted     TINYINT         NOT NULL DEFAULT 0 COMMENT '0 active, 1 deleted',
    PRIMARY KEY (id),
    KEY idx_product_category (category_id),
    KEY idx_product_status_sort (status, sort),
    KEY idx_product_deleted (deleted)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = 'Product table';

CREATE TABLE cart_item
(
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    user_id    BIGINT UNSIGNED NOT NULL COMMENT 'User id',
    product_id BIGINT UNSIGNED NOT NULL COMMENT 'Product id',
    quantity   INT UNSIGNED    NOT NULL DEFAULT 1 COMMENT 'Product quantity',
    selected   TINYINT         NOT NULL DEFAULT 1 COMMENT '0 unselected, 1 selected',
    created_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted    TINYINT         NOT NULL DEFAULT 0 COMMENT '0 active, 1 deleted',
    PRIMARY KEY (id),
    KEY idx_cart_user (user_id),
    KEY idx_cart_product (product_id),
    KEY idx_cart_user_product (user_id, product_id),
    KEY idx_cart_deleted (deleted)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = 'Shopping cart item table';

CREATE TABLE user_address
(
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    user_id         BIGINT UNSIGNED NOT NULL COMMENT 'User id',
    receiver_name   VARCHAR(50)     NOT NULL COMMENT 'Receiver name',
    receiver_phone  VARCHAR(20)     NOT NULL COMMENT 'Receiver phone',
    province        VARCHAR(50)     NOT NULL COMMENT 'Province',
    city            VARCHAR(50)     NOT NULL COMMENT 'City',
    district        VARCHAR(50)     NOT NULL COMMENT 'District',
    detail_address  VARCHAR(255)    NOT NULL COMMENT 'Detailed address',
    is_default      TINYINT         NOT NULL DEFAULT 0 COMMENT '0 normal, 1 default',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted         TINYINT         NOT NULL DEFAULT 0 COMMENT '0 active, 1 deleted',
    PRIMARY KEY (id),
    KEY idx_address_user (user_id),
    KEY idx_address_user_default (user_id, is_default),
    KEY idx_address_deleted (deleted)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = 'User shipping address table';

CREATE TABLE shop_order
(
    id               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    order_no         VARCHAR(64)     NOT NULL COMMENT 'Order number',
    user_id          BIGINT UNSIGNED NOT NULL COMMENT 'User id',
    status           VARCHAR(30)     NOT NULL DEFAULT 'PENDING_PAYMENT' COMMENT 'Order status',
    total_amount     DECIMAL(10, 2)  NOT NULL COMMENT 'Total amount before discounts',
    pay_amount       DECIMAL(10, 2)  NOT NULL COMMENT 'Actual payable amount',
    receiver_name    VARCHAR(50)     NOT NULL COMMENT 'Receiver name snapshot',
    receiver_phone   VARCHAR(20)     NOT NULL COMMENT 'Receiver phone snapshot',
    receiver_address VARCHAR(255)    NOT NULL COMMENT 'Receiver address snapshot',
    shipping_company VARCHAR(100)    NULL COMMENT 'Shipping company',
    tracking_no      VARCHAR(100)    NULL COMMENT 'Tracking number',
    payment_no       VARCHAR(64)     NULL COMMENT 'Payment number',
    paid_at          DATETIME        NULL COMMENT 'Paid time',
    shipped_at       DATETIME        NULL COMMENT 'Shipped time',
    completed_at     DATETIME        NULL COMMENT 'Completed time',
    cancelled_at     DATETIME        NULL COMMENT 'Cancelled time',
    created_at       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted          TINYINT         NOT NULL DEFAULT 0 COMMENT '0 active, 1 deleted',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_order_user_status (user_id, status),
    KEY idx_order_payment_no (payment_no),
    KEY idx_order_created_at (created_at),
    KEY idx_order_deleted (deleted)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = 'Order master table';

CREATE TABLE order_item
(
    id                     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    order_id               BIGINT UNSIGNED NOT NULL COMMENT 'Order id',
    order_no               VARCHAR(64)     NOT NULL COMMENT 'Order number',
    product_id             BIGINT UNSIGNED NOT NULL COMMENT 'Product id',
    product_name_snapshot  VARCHAR(150)    NOT NULL COMMENT 'Product name snapshot',
    product_image_snapshot VARCHAR(255)    NULL COMMENT 'Product image snapshot',
    unit_price_snapshot    DECIMAL(10, 2)  NOT NULL COMMENT 'Product unit price snapshot',
    quantity               INT UNSIGNED    NOT NULL COMMENT 'Quantity',
    subtotal               DECIMAL(10, 2)  NOT NULL COMMENT 'Line subtotal',
    created_at             DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at             DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted                TINYINT         NOT NULL DEFAULT 0 COMMENT '0 active, 1 deleted',
    PRIMARY KEY (id),
    KEY idx_order_item_order_id (order_id),
    KEY idx_order_item_order_no (order_no),
    KEY idx_order_item_product (product_id),
    KEY idx_order_item_deleted (deleted)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = 'Order item table';

CREATE TABLE payment
(
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    payment_no VARCHAR(64)     NOT NULL COMMENT 'Payment number',
    order_no   VARCHAR(64)     NOT NULL COMMENT 'Order number',
    user_id    BIGINT UNSIGNED NOT NULL COMMENT 'User id',
    provider   VARCHAR(30)     NOT NULL DEFAULT 'MOCK' COMMENT 'Payment provider',
    status     VARCHAR(30)     NOT NULL DEFAULT 'INIT' COMMENT 'INIT, SUCCESS, FAILED, TIMEOUT, CLOSED',
    amount     DECIMAL(10, 2)  NOT NULL COMMENT 'Payment amount',
    paid_at    DATETIME        NULL COMMENT 'Paid time',
    created_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted    TINYINT         NOT NULL DEFAULT 0 COMMENT '0 active, 1 deleted',
    PRIMARY KEY (id),
    UNIQUE KEY uk_payment_no (payment_no),
    KEY idx_payment_order_no (order_no),
    KEY idx_payment_user_status (user_id, status),
    KEY idx_payment_deleted (deleted)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = 'Payment table';

CREATE TABLE payment_notify_log
(
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    payment_no      VARCHAR(64)     NOT NULL COMMENT 'Payment number',
    order_no        VARCHAR(64)     NOT NULL COMMENT 'Order number',
    provider        VARCHAR(30)     NOT NULL DEFAULT 'MOCK' COMMENT 'Payment provider',
    notify_type     VARCHAR(30)     NOT NULL COMMENT 'Notify type',
    notify_payload  TEXT            NOT NULL COMMENT 'Raw notify payload',
    process_status  VARCHAR(30)     NOT NULL DEFAULT 'PENDING' COMMENT 'Process status',
    process_message VARCHAR(255)    NULL COMMENT 'Process message',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted         TINYINT         NOT NULL DEFAULT 0 COMMENT '0 active, 1 deleted',
    PRIMARY KEY (id),
    KEY idx_notify_payment_no (payment_no),
    KEY idx_notify_order_no (order_no),
    KEY idx_notify_process_status (process_status),
    KEY idx_notify_deleted (deleted)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = 'Payment notify log table';

CREATE TABLE inventory_log
(
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    product_id      BIGINT UNSIGNED NOT NULL COMMENT 'Product id',
    order_no        VARCHAR(64)     NULL COMMENT 'Related order number',
    change_type     VARCHAR(30)     NOT NULL COMMENT 'PAYMENT_DEDUCT, RELEASE, ADMIN_ADJUST',
    change_quantity INT             NOT NULL COMMENT 'Changed quantity',
    stock_before    INT UNSIGNED    NOT NULL COMMENT 'Stock before change',
    stock_after     INT UNSIGNED    NOT NULL COMMENT 'Stock after change',
    remark          VARCHAR(255)    NULL COMMENT 'Remark',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    deleted         TINYINT         NOT NULL DEFAULT 0 COMMENT '0 active, 1 deleted',
    PRIMARY KEY (id),
    KEY idx_inventory_product (product_id),
    KEY idx_inventory_order_no (order_no),
    KEY idx_inventory_change_type (change_type),
    KEY idx_inventory_deleted (deleted)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = 'Inventory change log table';

INSERT INTO `user`
    (id, username, email, phone, password_hash, role, status)
VALUES
    (1, 'admin', 'admin@example.com', '13800000001',
     '$2a$10$KHv6xQ5XYVhIgsuiKxUtzO9QUnCIbnOTrbLOwvKrLhNPU6MeRZm42', 'ADMIN', 'ENABLE'),
    (2, 'user', 'user@example.com', '13800000002',
     '$2a$10$SFihdkdvfjvZFTVvXlZWWeLo/fvGLd5cP/RlPLXwDSoojut/.4nNm', 'USER', 'ENABLE');

INSERT INTO product_category
    (id, name, parent_id, sort, status)
VALUES
    (1, '手机数码', 0, 10, 'ENABLE'),
    (2, '电脑办公', 0, 20, 'ENABLE'),
    (3, '生活家居', 0, 30, 'ENABLE');

INSERT INTO product
    (id, name, subtitle, description, category_id, price, stock, cover_image, status, sort)
VALUES
    (1, '智能手机 Pro', '高刷新率屏幕，适合日常学习和娱乐',
     'Demo 商品：用于展示商品列表、详情、购物车和订单流程。', 1, 3999.00, 100,
     'https://example.com/images/phone-pro.png', 'ON_SALE', 10),
    (2, '无线降噪耳机', '轻巧便携，支持模拟降噪卖点',
     'Demo 商品：用于后续测试商品快照和订单明细。', 1, 599.00, 200,
     'https://example.com/images/wireless-earbuds.png', 'ON_SALE', 20),
    (3, '机械键盘', '青轴手感，办公和编码练习都合适',
     'Demo 商品：用于测试库存扣减和购物车数量变化。', 2, 299.00, 80,
     'https://example.com/images/keyboard.png', 'ON_SALE', 30),
    (4, '不锈钢保温杯', '日常通勤和居家使用',
     'Demo 商品：用于丰富生活家居分类。', 3, 79.90, 150,
     'https://example.com/images/cup.png', 'DRAFT', 40);
