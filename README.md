# Personal Shop Demo / 个人自营商城 Demo

Personal Shop Demo 是一个用于技术学习和求职展示的前后端分离电商项目。项目不用于真实经营，不接入真实支付，不产生真实交易；后续支付模块会使用 MockPay 模拟支付。

## 技术栈

- 前端：Vue 3、TypeScript、Vite、Vue Router、Pinia、Axios、Element Plus
- 后端：Spring Boot 3.x、Java 21、Maven
- 后续计划：Spring Security、JWT、MyBatis-Plus、MySQL 8.x、Knife4j/Swagger、Docker Compose、Nginx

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

请先确保本机已安装并配置 JDK 21。

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

健康检查接口：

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

## 当前占位内容

- 前端仅包含首页占位视图和基础路由。
- 后端仅包含健康检查接口、统一返回和全局异常处理。
- 已有数据库初始化 SQL，但后端暂未配置数据源，也未接入 MyBatis-Plus。
- 暂未接入登录认证、JWT、商品接口、购物车、订单、库存、MockPay、后台管理和 Docker 部署。

## 下一轮建议

建议下一轮优先完成后端数据库接入：引入 MyBatis-Plus、MySQL Driver，配置数据源，并创建用户、商品分类和商品的 Entity / Mapper 基础代码。
