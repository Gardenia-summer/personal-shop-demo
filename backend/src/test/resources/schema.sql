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
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    username      VARCHAR(50)  NOT NULL,
    email         VARCHAR(100) NULL,
    phone         VARCHAR(20)  NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL DEFAULT 'USER',
    status        VARCHAR(20)  NOT NULL DEFAULT 'ENABLE',
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted       TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_test_user_username UNIQUE (username),
    CONSTRAINT uk_test_user_email UNIQUE (email),
    CONSTRAINT uk_test_user_phone UNIQUE (phone)
);

CREATE TABLE product_category
(
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    name       VARCHAR(100) NOT NULL,
    parent_id  BIGINT       NOT NULL DEFAULT 0,
    sort       INT          NOT NULL DEFAULT 0,
    status     VARCHAR(20)  NOT NULL DEFAULT 'ENABLE',
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted    TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
);

CREATE TABLE product
(
    id          BIGINT         NOT NULL AUTO_INCREMENT,
    name        VARCHAR(150)   NOT NULL,
    subtitle    VARCHAR(255)   NULL,
    description VARCHAR(20000) NULL,
    category_id BIGINT         NOT NULL,
    price       DECIMAL(10, 2) NOT NULL,
    stock       INT            NOT NULL DEFAULT 0,
    cover_image VARCHAR(255)   NULL,
    status      VARCHAR(20)    NOT NULL DEFAULT 'DRAFT',
    sort        INT            NOT NULL DEFAULT 0,
    created_at  TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted     TINYINT        NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
);

CREATE TABLE cart_item
(
    id         BIGINT    NOT NULL AUTO_INCREMENT,
    user_id    BIGINT    NOT NULL,
    product_id BIGINT    NOT NULL,
    quantity   INT       NOT NULL DEFAULT 1,
    selected   TINYINT   NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted    TINYINT   NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
);

CREATE TABLE user_address
(
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    user_id         BIGINT       NOT NULL,
    receiver_name   VARCHAR(50)  NOT NULL,
    receiver_phone  VARCHAR(20)  NOT NULL,
    province        VARCHAR(50)  NOT NULL,
    city            VARCHAR(50)  NOT NULL,
    district        VARCHAR(50)  NOT NULL,
    detail_address  VARCHAR(255) NOT NULL,
    is_default      TINYINT      NOT NULL DEFAULT 0,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted         TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
);

CREATE TABLE shop_order
(
    id               BIGINT         NOT NULL AUTO_INCREMENT,
    order_no         VARCHAR(64)    NOT NULL,
    user_id          BIGINT         NOT NULL,
    status           VARCHAR(30)    NOT NULL DEFAULT 'PENDING_PAYMENT',
    total_amount     DECIMAL(10, 2) NOT NULL,
    pay_amount       DECIMAL(10, 2) NOT NULL,
    receiver_name    VARCHAR(50)    NOT NULL,
    receiver_phone   VARCHAR(20)    NOT NULL,
    receiver_address VARCHAR(255)   NOT NULL,
    shipping_company VARCHAR(100)   NULL,
    tracking_no      VARCHAR(100)   NULL,
    payment_no       VARCHAR(64)    NULL,
    paid_at          TIMESTAMP      NULL,
    shipped_at       TIMESTAMP      NULL,
    completed_at     TIMESTAMP      NULL,
    cancelled_at     TIMESTAMP      NULL,
    created_at       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted          TINYINT        NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_test_order_no UNIQUE (order_no)
);

CREATE TABLE order_item
(
    id                     BIGINT         NOT NULL AUTO_INCREMENT,
    order_id               BIGINT         NOT NULL,
    order_no               VARCHAR(64)    NOT NULL,
    product_id             BIGINT         NOT NULL,
    product_name_snapshot  VARCHAR(150)   NOT NULL,
    product_image_snapshot VARCHAR(255)   NULL,
    unit_price_snapshot    DECIMAL(10, 2) NOT NULL,
    quantity               INT            NOT NULL,
    subtotal               DECIMAL(10, 2) NOT NULL,
    created_at             TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at             TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted                TINYINT        NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
);

CREATE TABLE payment
(
    id         BIGINT         NOT NULL AUTO_INCREMENT,
    payment_no VARCHAR(64)    NOT NULL,
    order_no   VARCHAR(64)    NOT NULL,
    user_id    BIGINT         NOT NULL,
    provider   VARCHAR(30)    NOT NULL DEFAULT 'MOCK',
    status     VARCHAR(30)    NOT NULL DEFAULT 'INIT',
    amount     DECIMAL(10, 2) NOT NULL,
    paid_at    TIMESTAMP      NULL,
    created_at TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted    TINYINT        NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_test_payment_no UNIQUE (payment_no)
);

CREATE TABLE payment_notify_log
(
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    payment_no      VARCHAR(64)   NOT NULL,
    order_no        VARCHAR(64)   NOT NULL,
    provider        VARCHAR(30)   NOT NULL DEFAULT 'MOCK',
    notify_type     VARCHAR(30)   NOT NULL,
    notify_payload  VARCHAR(4000) NOT NULL,
    process_status  VARCHAR(30)   NOT NULL DEFAULT 'PENDING',
    process_message VARCHAR(255)  NULL,
    created_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted         TINYINT       NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
);

CREATE TABLE inventory_log
(
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    product_id      BIGINT       NOT NULL,
    order_no        VARCHAR(64)  NULL,
    change_type     VARCHAR(30)  NOT NULL,
    change_quantity INT          NOT NULL,
    stock_before    INT          NOT NULL,
    stock_after     INT          NOT NULL,
    remark          VARCHAR(255) NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted         TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
);
