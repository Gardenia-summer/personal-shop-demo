# Personal Shop Demo / 个人自营商城 Demo

Personal Shop Demo 是一个用于技术学习和求职展示的前后端分离电商项目。项目不用于真实经营，不接入真实支付，不产生真实交易；后续支付模块会使用 MockPay 模拟支付。

## 技术栈

- 前端：Vue 3、TypeScript、Vite、Vue Router、Pinia、Axios、Element Plus
- 后端：Spring Boot 3.x、Java 21、Maven、Spring Security、JWT、MyBatis-Plus
- 数据库：MySQL 8.x
- 后续计划：Knife4j/Swagger、Docker Compose、Nginx

## 目录结构

```text
Personshop/
  frontend/              # Vue 3 + TypeScript + Vite 前端项目
  backend/               # Spring Boot 3.x 后端项目
  sql/                   # 数据库初始化脚本
  README.md              # 项目说明
  .gitignore             # Git 忽略规则
```

## 前端启动

```powershell
cd frontend
npm install
npm run dev
```

默认访问地址：

```text
http://localhost:5173
```

前端开发环境已将 `/api` 代理到后端：

```text
http://localhost:8080
```

## 后端启动

请先确保本机已安装并配置 JDK 21，并已经执行 `sql/init.sql`。开发环境默认连接：

```text
jdbc:mysql://localhost:3306/personal_shop
```

数据库密码和 JWT 密钥通过环境变量传入，不要把真实密钥提交到 Git：

```powershell
cd backend
$env:DB_USERNAME="root"
$env:DB_PASSWORD="你的本地 MySQL 密码"
$env:JWT_SECRET="请替换为至少 32 字节的随机字符串"
.\mvnw.cmd spring-boot:run
```

如果本地 `root` 账号没有密码，可不设置 `DB_PASSWORD`。项目内的 JWT 默认值只用于本地 Demo，部署时必须通过 `JWT_SECRET` 覆盖。

后端测试使用独立的 H2 内存数据库，不会修改本地 MySQL：

```powershell
cd backend
.\mvnw.cmd clean test
```

健康检查接口需要携带登录 token：

```text
GET http://localhost:8080/api/health
```

## 数据库初始化

本项目使用 MySQL 8.x。初始化脚本位置：

```text
sql/init.sql
```

如果本机已安装 MySQL 命令行客户端，可以在项目根目录执行：

```powershell
mysql -uroot -p < sql/init.sql
```

也可以使用 MySQL Workbench、DataGrip 等数据库工具打开 `sql/init.sql` 后整段执行。

脚本会自动创建并使用数据库：

```sql
CREATE DATABASE IF NOT EXISTS personal_shop;
USE personal_shop;
```

初始化后可以用下面的 SQL 简单验证：

```sql
USE personal_shop;
SHOW TABLES;
SELECT username, role, status FROM `user`;
SELECT name, price, stock FROM product;
```

## 数据表说明

- `user`：保存用户账号、联系方式、密码哈希、角色和账号状态。
- `product_category`：保存商品分类，支持一级/多级分类和排序。
- `product`：保存商品基础信息、价格、库存、封面、状态和排序。
- `cart_item`：保存用户购物车商品、数量和是否选中。
- `user_address`：保存用户收货地址和默认地址标记。
- `shop_order`：保存订单主信息、金额、收货快照、支付单号和关键时间节点。
- `order_item`：保存订单商品明细和商品快照，避免商品后续修改影响历史订单。
- `payment`：保存 MockPay 支付单、支付状态、金额和支付时间。
- `payment_notify_log`：保存支付回调原始内容、处理状态和处理消息，为后续幂等排查服务。
- `inventory_log`：保存库存扣减/回滚流水，记录变更前后库存和关联订单。

所有表使用 `BIGINT` 主键，并统一包含 `created_at`、`updated_at`、`deleted` 字段。`deleted = 0` 表示未删除，`deleted = 1` 表示已删除。

## 测试账号

初始化脚本会写入两个测试账号，密码仅用于本地 Demo：

| 用户名 | 密码 | 角色 |
| --- | --- | --- |
| admin | 123456 | ADMIN |
| user | 123456 | USER |

SQL 中保存的是 BCrypt 密码哈希，不保存明文密码。

## 登录注册与 JWT

后端认证接口：

| 方法 | 地址 | 说明 | 是否放行 |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | 注册普通用户 | 是 |
| `POST` | `/api/auth/login` | 登录并返回 JWT | 是 |
| `GET` | `/api/auth/me` | 获取当前登录用户 | 否 |
| `GET` | `/api/admin/health` | 验证 ADMIN 权限 | 仅 ADMIN |

JWT 至少包含 `userId`、`username`、`role`，默认有效期为 2 小时。前端会保存 token 和用户信息，请求时自动添加：

```text
Authorization: Bearer <token>
```

Spring Security 规则：

- `POST /api/auth/register`、`POST /api/auth/login`：匿名访问。
- `GET /api/products/**`：匿名访问。
- `/api/admin/**`：必须登录且角色为 `ADMIN`。
- 其余接口：必须登录。

前端页面：

- `/login`：账号登录，支持快速填入两个测试账号。
- `/register`：注册普通用户。
- `/`：登录后的账户页，可验证普通接口和 ADMIN 接口。

可以直接在网页中验证权限，也可以在 PowerShell 中执行：

```powershell
$body = @{ username = "admin"; password = "123456" } | ConvertTo-Json
$login = Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/auth/login" -ContentType "application/json" -Body $body
$token = $login.data.token
Invoke-RestMethod -Uri "http://localhost:8080/api/auth/me" -Headers @{ Authorization = "Bearer $token" }
Invoke-RestMethod -Uri "http://localhost:8080/api/admin/health" -Headers @{ Authorization = "Bearer $token" }
```

把用户名改为 `user` 后访问 `/api/admin/health`，应返回 HTTP `403` 和“权限不足，无法访问该资源”。

## 本轮已完成

- 创建单仓库项目骨架。
- 初始化 Vue 3 + TypeScript + Vite 前端结构。
- 将后端调整为 Spring Boot 3.5.16 + Java 21 + Maven。
- 创建后端基础分层包结构。
- 添加统一返回类 `ApiResponse`。
- 添加全局异常处理 `GlobalExceptionHandler`。
- 添加 `application.yml` 和 `application-dev.yml`。
- 添加后端健康检查占位接口。
- 添加 MySQL 初始化脚本 `sql/init.sql`。
- 创建用户、商品分类、商品、购物车、地址、订单、支付、支付回调日志和库存流水表。
- 添加基础测试账号、分类和商品数据。
- 接入 MyBatis-Plus 和 MySQL 数据源。
- 实现用户注册、登录、当前用户接口和 BCrypt 密码存储。
- 实现 JWT 生成、解析、过期处理和请求过滤器。
- 实现 Spring Security 匿名、登录用户和 ADMIN 权限规则。
- 新增前端登录页、注册页、Pinia 用户状态、Axios 拦截器和路由守卫。

## 当前占位内容

- 商品列表和详情接口尚未实现，`GET /api/products/**` 目前仅配置了匿名放行规则。
- 购物车、地址、订单、库存、MockPay 和正式后台管理业务尚未实现。
- 当前 ADMIN 接口只有权限验证用的 `/api/admin/health`。
- 尚未接入 Knife4j/Swagger、Docker Compose 和 Nginx。

## 下一轮建议

建议下一轮实现商品分类、商品列表和商品详情：补齐 Product / ProductCategory 的 Entity、Mapper、Service、Controller，并在前端加入公开商品列表页。
