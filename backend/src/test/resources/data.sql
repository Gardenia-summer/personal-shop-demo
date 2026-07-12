INSERT INTO `user`
    (id, username, email, phone, password_hash, role, status, deleted)
VALUES
    (1, 'admin', 'admin@example.com', '13800000001',
     '$2a$10$KHv6xQ5XYVhIgsuiKxUtzO9QUnCIbnOTrbLOwvKrLhNPU6MeRZm42', 'ADMIN', 'ENABLE', 0),
    (2, 'user', 'user@example.com', '13800000002',
     '$2a$10$SFihdkdvfjvZFTVvXlZWWeLo/fvGLd5cP/RlPLXwDSoojut/.4nNm', 'USER', 'ENABLE', 0);

INSERT INTO product_category
    (id, name, parent_id, sort, status, deleted)
VALUES
    (1, '手机数码', 0, 10, 'ENABLE', 0),
    (2, '电脑办公', 0, 20, 'ENABLE', 0),
    (3, '停用分类', 0, 30, 'DISABLE', 0);

INSERT INTO product
    (id, name, subtitle, description, category_id, price, stock, cover_image, status, sort, deleted)
VALUES
    (1, '智能手机 Pro', '高刷新率屏幕', '公开商品详情', 1, 3999.00, 100, NULL, 'ON_SALE', 10, 0),
    (2, '机械键盘', '青轴手感', '公开商品详情', 2, 299.00, 80, NULL, 'ON_SALE', 20, 0),
    (3, '草稿耳机', '尚未发布', '草稿商品', 1, 599.00, 20, NULL, 'DRAFT', 30, 0),
    (4, '下架手机', '暂停售卖', '下架商品', 1, 1999.00, 10, NULL, 'OFF_SALE', 40, 0),
    (5, '已删除商品', '不可查询', '逻辑删除商品', 1, 9.90, 1, NULL, 'ON_SALE', 50, 1);
