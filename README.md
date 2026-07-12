# Personal Shop Demo / 个人自营商城 Demo

Personal Shop Demo 是一个用于技术学习和求职展示的前后端分离电商项目。项目不用于真实经营，不接入真实支付，不产生真实交易；支付模块使用 MockPay 模拟支付。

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

如果本机已安装 MySQL 命令行客户端，先在 PowerShell 中登录并指定 UTF-8：

```powershell
mysql --default-character-set=utf8mb4 -uroot -p
```

输入密码并进入 `mysql>` 后执行；请按自己的项目位置调整路径：

```sql
source E:/AIProjects/Personshop/sql/init.sql;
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

已经初始化过数据库的项目不要重新执行完整的 `init.sql`，本轮只需要执行物流字段增量迁移：

```sql
source E:/AIProjects/Personshop/sql/migrations/20260712_add_order_shipping.sql;
```

该脚本可重复执行，会在 `shop_order` 缺少字段时添加 `shipping_company` 和 `tracking_no`，不会删除现有订单或演示数据。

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

## 商品模块

用户端接口：

| 方法 | 地址 | 说明 |
| --- | --- | --- |
| `GET` | `/api/products` | 查询已上架商品，支持 `page`、`size`、`keyword`、`categoryId` |
| `GET` | `/api/products/{id}` | 查询已上架商品详情 |
| `GET` | `/api/products/categories` | 查询启用的商品分类 |

管理员接口：

| 方法 | 地址 | 说明 |
| --- | --- | --- |
| `GET` | `/api/admin/products` | 分页查询未删除商品，支持关键词和状态筛选 |
| `GET` | `/api/admin/products/{id}` | 查询后台商品详情 |
| `POST` | `/api/admin/products` | 新增商品，默认状态为 `DRAFT` |
| `PUT` | `/api/admin/products/{id}` | 编辑商品基础信息 |
| `DELETE` | `/api/admin/products/{id}` | 逻辑删除商品 |
| `PUT` | `/api/admin/products/{id}/status` | 修改商品状态 |
| `PUT` | `/api/admin/products/{id}/stock` | 修改商品库存，库存不能小于 0 |

商品状态：

- `DRAFT`：草稿，用户端不可见。
- `ON_SALE`：已上架，用户端可以查询。
- `OFF_SALE`：已下架，用户端不可见。

商品价格在后端使用 `BigDecimal`，数据库使用 `DECIMAL(10,2)`。商品图片第一版只保存 URL，暂不提供真实上传。

如果已经执行过旧版 `init.sql`，不需要为了商品模块重新初始化数据库；现有 `product.status` 字段可以直接保存新增状态。重新执行完整脚本会删除并重建演示数据。

## 购物车与收货地址模块

购物车接口：

| 方法 | 地址 | 说明 |
| --- | --- | --- |
| `GET` | `/api/cart` | 查询当前登录用户的购物车和选中商品合计 |
| `POST` | `/api/cart/items` | 加入购物车；同一商品重复加入时累加数量 |
| `PUT` | `/api/cart/items/{id}` | 修改当前用户购物车项的数量或选中状态 |
| `DELETE` | `/api/cart/items/{id}` | 逻辑删除当前用户的购物车项 |
| `DELETE` | `/api/cart` | 清空当前用户购物车 |

收货地址接口：

| 方法 | 地址 | 说明 |
| --- | --- | --- |
| `GET` | `/api/addresses` | 查询当前登录用户的地址列表 |
| `POST` | `/api/addresses` | 新增地址；第一条地址自动设为默认地址 |
| `PUT` | `/api/addresses/{id}` | 修改当前用户的地址 |
| `DELETE` | `/api/addresses/{id}` | 逻辑删除当前用户的地址 |
| `PUT` | `/api/addresses/{id}/default` | 将地址设为当前用户的唯一默认地址 |

以上接口都需要 JWT。后端只从登录上下文获取用户 ID，不接收前端指定的用户 ID；购物车金额使用数据库中的商品价格计算。加入或增加商品数量时会校验商品已上架、库存充足且数量大于 0。

## 订单模块

用户接口：

| 方法 | 地址 | 说明 |
| --- | --- | --- |
| `POST` | `/api/orders` | 使用收货地址和商品数量创建待支付订单 |
| `GET` | `/api/orders` | 分页查询当前用户订单，可按 `status` 筛选 |
| `GET` | `/api/orders/{orderNo}` | 查询当前用户订单详情 |
| `PUT` | `/api/orders/{orderNo}/cancel` | 取消当前用户的待支付订单 |
| `PUT` | `/api/orders/{orderNo}/confirm` | 当前用户确认自己的已发货订单 |

管理员接口：

| 方法 | 地址 | 说明 |
| --- | --- | --- |
| `GET` | `/api/admin/orders` | 分页查询全部订单，支持 `status` 和 `orderNo` 搜索 |
| `GET` | `/api/admin/orders/{orderNo}` | 查询任意未删除订单详情 |
| `PUT` | `/api/admin/orders/{orderNo}/ship` | 管理员填写物流信息并发货 |

创建订单请求只包含地址、商品 ID 和数量，不接收商品价格：

```json
{
  "addressId": 1,
  "items": [
    { "productId": 1, "quantity": 2 }
  ]
}
```

后端在同一个数据库事务中执行：验证地址属于当前用户、合并重复商品、查询商品真实价格、校验上架状态和库存、写入 `shop_order`、写入带名称/图片/单价快照的 `order_item`、创建 `provider = MOCK` 且 `status = INIT` 的 `payment`，最后清理对应购物车项。创建订单时不扣减库存，也不写 `inventory_log`；库存会在 MockPay 支付成功时扣减。

订单状态包括 `PENDING_PAYMENT`、`PAID`、`SHIPPED`、`COMPLETED`、`CANCELLED` 和预留的 `REFUNDED`。主要流转规则如下：

- `PENDING_PAYMENT -> PAID`：MockPay 成功，扣减库存并记录支付时间。
- `PAID -> SHIPPED`：仅管理员可以填写物流公司和物流单号后发货，并记录 `shipped_at`。
- `SHIPPED -> COMPLETED`：仅订单所属用户可以确认收货，并记录 `completed_at`。
- `PENDING_PAYMENT -> CANCELLED`：仅订单所属用户可以取消，并记录 `cancelled_at`。

发货和确认收货都使用状态条件更新。非目标状态、重复发货和重复确认会返回清晰的业务错误，不会覆盖已有物流或完成信息。

现有数据库不需要为本轮重新执行 `init.sql`，代码会显式写入支付渠道和状态。全新初始化时，`payment` 的默认值也已更新为 `MOCK / INIT`。

## MockPay 模拟支付

| 方法 | 地址 | 说明 |
| --- | --- | --- |
| `POST` | `/api/payments/mock/success` | 模拟支付成功，更新订单并扣减库存 |
| `POST` | `/api/payments/mock/fail` | 模拟支付失败，订单保持待支付 |
| `POST` | `/api/payments/mock/timeout` | 模拟支付超时，订单保持待支付 |
| `GET` | `/api/payments/{paymentNo}` | 查询当前用户自己的支付记录 |

三个模拟通知接口都接收支付单号和金额：

```json
{
  "paymentNo": "PAY202607121200000001ABCDEF1234",
  "amount": 3999.00
}
```

支付状态包括 `INIT`、`SUCCESS`、`FAILED`、`TIMEOUT` 和 `CLOSED`。成功处理会在同一事务中锁定支付单和订单，校验通知金额、支付单金额和订单应付金额一致，再按商品 ID 顺序锁定商品、条件扣减库存、写入 `inventory_log`、更新 `payment` 为 `SUCCESS`、更新 `shop_order` 为 `PAID`，最后写入 `payment_notify_log`。

支付成功幂等规则：同一个 `paymentNo` 再次收到 success 时，如果支付单已经是 `SUCCESS` 且订单已经是 `PAID`，接口仍返回成功，但不会再次扣库存或写库存流水，只会新增一条已幂等处理的通知日志。已取消订单和已关闭支付单不能支付成功。

金额不一致、库存不足等业务异常会回滚支付主事务。失败原因通过独立的 `REQUIRES_NEW` 事务写入 `payment_notify_log`，因此可以保留排查记录，同时不会留下部分库存或状态更新。

前端页面：

- `/login`：账号登录，支持快速填入两个测试账号。
- `/register`：注册普通用户。
- `/`：登录后的账户页，可验证普通接口和 ADMIN 接口。
- `/products`：公开商品列表，支持关键词、分类和分页。
- `/products/:id`：公开商品详情。
- `/cart`：登录用户的购物车，可修改数量、勾选、删除和清空商品。
- `/profile/addresses`：登录用户的收货地址管理。
- `/checkout`：展示已选商品、选择收货地址并提交订单。
- `/mock-pay?orderNo=xxx&paymentNo=xxx`：MockPay 模拟收银台，可模拟成功、失败和超时。
- `/payment-result?paymentNo=xxx`：查询后端支付记录并展示支付结果。
- `/orders`：当前用户订单列表，可筛选、查看、取消或继续支付。
- `/orders/:orderNo`：当前用户订单详情；已发货订单可确认收货并查看物流信息。
- `/admin/products`：管理员商品列表，可调整状态和库存。
- `/admin/products/create`：管理员新增商品。
- `/admin/products/:id/edit`：管理员编辑商品。
- `/admin/orders`：管理员订单列表，可按状态和订单号查询。
- `/admin/orders/:orderNo`：管理员订单详情；已支付订单可填写物流公司和物流单号后发货。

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
- 实现商品实体、分类实体、MyBatis-Plus 分页和逻辑删除查询。
- 实现用户端商品分页、搜索、分类筛选和详情接口。
- 实现管理员商品新增、编辑、逻辑删除、状态和库存接口。
- 新增公开商品列表、商品详情和三个管理员商品页面。
- 实现购物车查询、加入、累加、修改、逻辑删除和清空接口。
- 实现收货地址查询、新增、修改、逻辑删除和唯一默认地址接口。
- 新增 `cartStore`、购物车页、地址管理页和结算地址选择区域。
- 添加购物车与地址的用户隔离、业务规则和逻辑删除集成测试。
- 实现订单事务创建、商品快照、服务端金额计算和唯一业务单号。
- 实现当前用户订单列表、详情和待支付订单取消接口。
- 实现管理员订单分页、状态筛选、订单号搜索和详情接口。
- 创建 `MOCK / INIT` 支付记录，并预留库存流水实体和 Mapper。
- 新增结算提交、MockPay、用户订单和管理员订单页面。
- 添加服务端价格、事务、权限隔离、取消状态和支付记录集成测试。
- 实现 MockPay 成功、失败、超时和支付记录查询接口。
- 实现支付成功行锁与幂等处理、库存扣减和库存流水。
- 实现支付通知成功日志和独立事务失败留痕。
- 新增 MockPay 三种模拟操作和支付结果页面。
- 添加重复成功、金额篡改、库存不足和取消订单支付测试。
- 实现管理员对已支付订单发货，保存物流公司、物流单号和发货时间。
- 实现订单所属用户确认收货，保存完成时间并校验订单状态。
- 新增管理员发货弹窗、用户确认收货按钮和订单物流信息展示。
- 添加发货权限、状态流转、用户归属和重复操作集成测试。

## 当前占位内容

- 退款和库存回滚尚未实现。
- 商品图片目前只保存 URL，没有真实上传服务。
- 尚未接入 Knife4j/Swagger、Docker Compose 和 Nginx。

## 下一轮建议

建议下一轮实现后台订单操作审计与取消后的库存/退款策略，或开始接入 Knife4j/Swagger，为现有接口生成可展示、可调试的 API 文档。
