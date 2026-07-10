INSERT INTO `user`
    (id, username, email, phone, password_hash, role, status, deleted)
VALUES
    (1, 'admin', 'admin@example.com', '13800000001',
     '$2a$10$KHv6xQ5XYVhIgsuiKxUtzO9QUnCIbnOTrbLOwvKrLhNPU6MeRZm42', 'ADMIN', 'ENABLE', 0),
    (2, 'user', 'user@example.com', '13800000002',
     '$2a$10$SFihdkdvfjvZFTVvXlZWWeLo/fvGLd5cP/RlPLXwDSoojut/.4nNm', 'USER', 'ENABLE', 0);
