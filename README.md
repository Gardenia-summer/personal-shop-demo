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

## 本轮已完成

- 创建单仓库项目骨架。
- 初始化 Vue 3 + TypeScript + Vite 前端结构。
- 将后端调整为 Spring Boot 3.5.16 + Java 21 + Maven。
- 创建后端基础分层包结构。
- 添加统一返回类 `ApiResponse`。
- 添加全局异常处理 `GlobalExceptionHandler`。
- 添加 `application.yml` 和 `application-dev.yml`。
- 添加后端健康检查占位接口。

## 当前占位内容

- 前端仅包含首页占位视图和基础路由。
- 后端仅包含健康检查接口、统一返回和全局异常处理。
- 暂未接入数据库、登录认证、JWT、商品、购物车、订单、库存、MockPay、后台管理和 Docker 部署。

## 下一轮建议

建议下一轮优先完成后端基础能力：引入 MyBatis-Plus、MySQL 连接配置、数据库初始化 SQL，并设计用户、商品、购物车、订单等核心表结构。
