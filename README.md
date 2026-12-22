# 绿循 GreenLoop

基于 **Spring Boot + MySQL + Vue 3** 的垃圾分类与回收多端系统，课程大作业项目。界面采用极简风格：白底、细边框、单一绿色强调色，尽量减少装饰和视觉噪音。

包含 **居民端 H5、回收员端 H5、管理端 Web** 三个终端，后端提供 REST API 与原生 WebSocket 实时通知，默认使用 H2 文件数据库开箱运行，也提供 MySQL 与 Docker 部署方案。

## 1. 功能

### 居民端

- 四分类知识库、名称/别名搜索、投放提示
- 预约上门回收：地址、日期、时段、多品类、预估重量
- 我的订单、状态时间线、取消订单
- 订单实时通知、站内信、未读数
- 积分账户、积分流水、积分商城兑换

### 回收员端

- 接单大厅、实时新订单提醒
- 抢单（条件更新，防止并发超卖）
- 到达现场、逐品类称重、完成订单
- 我的任务、完成量与回收重量统计

### 管理端

- 数据看板：用户、订单、待派单、累计回收、7 日趋势
- 垃圾分类/条目 CRUD、上下架
- 回收订单查询、详情、取消
- 用户/回收员管理、账号禁用
- 积分商品管理、库存维护

## 2. 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Java 21、Spring Boot 3.5、Spring Security、Spring Data JPA、Bean Validation |
| 鉴权 | JWT（jjwt 0.12）、BCrypt、角色 + 数据归属校验 |
| 实时 | 原生 WebSocket + JSON 消息，离线消息落库 |
| 数据库 | H2（默认，文件模式）/ MySQL 8 |
| 前端 | Vue 3、Vue Router、Vite 6、手写设计系统 |
| 部署 | Docker Compose、Nginx、Let’s Encrypt |

## 3. 目录结构

```text
垃圾分类系统大作业/
├─ backend/                    Spring Boot 后端
│  ├─ src/main/java/com/greenloop/
│  │  ├─ config/               安全、WebSocket、种子数据
│  │  ├─ domain/               12 个 JPA 实体
│  │  ├─ repository/           数据访问
│  │  ├─ security/             JWT 与登录用户
│  │  ├─ service/              认证、订单、消息、积分、商城、后台
│  │  ├─ web/                  控制器与 DTO
│  │  └─ ws/                   WebSocket 会话与握手
│  ├─ src/main/resources/static/  构建后的三端 SPA
│  └─ data/                    H2 数据文件（首次运行生成）
├─ frontend/                   Vue 3 源码（三端共用一个 SPA）
├─ sql/schema.sql              MySQL 建表脚本（可选）
├─ deploy/                     Docker Compose / Nginx
├─ docs/                       设计与分工方案、验收材料、截图
├─ scripts/                    启动、API/WS 测试脚本
├─ 启动项目.bat                Windows 一键启动
└─ README.md
```

## 4. 快速启动（Windows，默认 H2）

要求：**JDK 21**、**Maven 3.9+**。Node.js 只在修改前端源码时需要。

```bat
双击 启动项目.bat
```

或手动：

```powershell
cd backend
mvn -gs ..\scripts\settings.xml -s ..\scripts\settings.xml -DskipTests package
java -jar target\greenloop.jar
```

打开：

- 居民端：<http://127.0.0.1:8081/u/login>
- 回收员端：<http://127.0.0.1:8081/r/login>
- 管理端：<http://127.0.0.1:8081/admin/login>
- H2 控制台：<http://127.0.0.1:8081/h2-console>（JDBC URL：`jdbc:h2:file:./data/greenloop`，用户 `sa`，密码为空）

> 端口使用 **8081**，因为本机 8080 可能被其他程序占用；如需要可修改 `backend/src/main/resources/application.yml` 的 `server.port`，并同步修改 `frontend/vite.config.js` 的代理。

### 演示账号

| 角色 | 用户名 | 密码 |
|---|---|---|
| 管理员 | `admin` | `admin123` |
| 居民 | `user` | `user123` |
| 居民 2 | `user2` | `user123` |
| 回收员 | `recycler` | `recycler123` |
| 回收员 2 | `recycler2` | `recycler123` |

演示账号初始积分：`user` 3000 分、`user2` 1500 分，足够反复测试商城兑换。

首次启动会自动写入 4 个分类、27 个垃圾条目、2 个居民、2 个回收员、商品、积分与演示订单。删除 `backend/data/` 后重启可重新初始化。

## 5. 切换到 MySQL

```sql
CREATE DATABASE greenloop CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'greenloop'@'localhost' IDENTIFIED BY 'greenloop123';
GRANT ALL PRIVILEGES ON greenloop.* TO 'greenloop'@'localhost';
FLUSH PRIVILEGES;
```

```powershell
cd backend
$env:SPRING_PROFILES_ACTIVE="mysql"
$env:DB_USER="greenloop"
$env:DB_PASSWORD="greenloop123"
java -jar target\greenloop.jar
```

也可以先执行 `sql/schema.sql`，应用会自动建表并写入种子数据。生产环境请修改 JWT secret 与数据库密码。

## 6. 前端开发

```powershell
cd frontend
pnpm install
pnpm run dev
```

Vite 开发服务器 `http://127.0.0.1:5173`，`/api` 与 `/ws` 已代理到 `8081`。

构建并复制到后端：

```powershell
pnpm run build
Remove-Item ..\backend\src\main\resources\static\* -Recurse -Force
Copy-Item .\dist\* ..\backend\src\main\resources\static\ -Recurse -Force
```

> 仓库已经包含构建后的 `backend/src/main/resources/static/`，不装 Node 也能直接运行。

## 7. 接口与实时消息

- 统一响应：`{ code, message, data, traceId }`，`code=0` 成功。
- 鉴权：`Authorization: Bearer <token>`，登录 2 小时有效。
- WebSocket：`ws://127.0.0.1:8081/ws?token=<token>`，个人消息格式 `{type:"MESSAGE", message:{...}}`。
- 关键接口：
  - `POST /api/auth/login`
  - `GET /api/categories`、`GET /api/items?keyword=`
  - `POST /api/orders`、`GET /api/orders`、`POST /api/orders/{id}/accept|arrive|complete|cancel`
  - `GET /api/messages`、`GET /api/messages/unread-count`
  - `GET /api/points/account`、`GET /api/mall/products`、`POST /api/mall/orders`
  - `GET /api/admin/stats/overview`、`GET /api/admin/items`、`PUT /api/admin/items/{id}`

### 自动测试

```powershell
python scripts/test_api.py
node scripts/test_ws.mjs
```

`test_api.py` 会跑通“登录 → 下单 → 抢单 → 到达 → 完成 → 积分 → 兑换 → 后台统计”；
`test_ws.mjs` 会验证居民下单后回收员 WebSocket 收到新订单消息。

## 8. Docker 部署

```powershell
cd deploy
Copy-Item .env.example .env
docker compose up -d --build
```

默认通过 `http://服务器IP/` 访问（Nginx 80 端口反代到 app:8081）。生产环境请在 `deploy/nginx.conf` 中配置域名与 HTTPS 证书，并把 80 跳转到 443。

服务器建议：2 核 4G、Ubuntu 22.04/24.04、安全组只开放 22/80/443。

## 9. 两个人如何提交 GitHub

1. 新建 GitHub 仓库 `greenloop-garbage-classification`，邀请两名成员为 Collaborator。
2. 两名成员各自在本仓库设置 GitHub 身份（不要用 Gitee 的 noreply）：

```powershell
git config user.name "你的 GitHub 用户名"
git config user.email "<GitHub数字ID>+<github用户名>@users.noreply.github.com"
```

3. 建议分支：`main` 保护，`develop` 集成，`feat/*`、`fix/*` 功能分支。
4. 每人每周至少 6 次有意义提交，覆盖 4 周；提交信息使用 `feat(order): ...`、`fix(ws): ...`。
5. 用 GitHub Insights → Contributors 和 `git shortlog -sne` 证明两人都有持续贡献。

> 本目录已执行 `git init`，但**没有代替任何人提交**。首次提交请由两位成员用各自 GitHub 身份完成，避免贡献记录归属错误。

## 10. 验收对照

| 验收点 | 本项目对应 |
|---|---|
| 前端增删改 → 后端 → 数据库 | 管理端知识库/订单/用户/商品；居民下单、兑换；H2/MySQL 数据实时变化 |
| 多端互动 | 居民下单后回收员 WebSocket 1 秒内收到；接单后居民收到通知；离线消息可补拉 |
| GitHub 每人提交 | 见第 9 节；代码已按模块拆分，便于两人分别提交 |
| 不同网络访问 | Docker + Nginx 公网部署；WebSocket 已配置 Upgrade |

## 11. 项目报告与答辩材料

- [项目报告（终稿，Word）](docs/软件工程与UML1班第8组_郭锦洋陈一赫_绿循垃圾分类与回收多端系统_项目报告.docx)
- [项目报告（PDF）](docs/软件工程与UML1班第8组_郭锦洋陈一赫_绿循垃圾分类与回收多端系统_项目报告.pdf)
- [接口与代码定位对照表](docs/接口代码对照表.md)
- [答辩速答](docs/答辩速答.md)
- [验收前检查清单](docs/验收前检查清单.md)
- [验收记录](docs/验收记录.md)
- [旧版设计与分工方案（早期规划过程稿，以实际代码为准）](docs/绿循_垃圾分类系统_设计与分工方案.docx)
- 截图目录：`docs/screenshots/`
- 提交材料目录：`提交材料/`（含项目代码压缩包、报告、邮件草稿与提交检查清单）

![登录](docs/screenshots/01-login.png)
![居民首页](docs/screenshots/02-user-home.png)
![管理看板](docs/screenshots/06-admin-dashboard.png)

## 12. 已知边界

- 未接入真实支付、真实地图导航、短信和微信登录。
- 图片识别为可选能力，当前演示以关键词查询为主。
- 密码/JWT 密钥为课程演示默认值，公网部署前必须替换。
- H2 适合本地演示；正式部署建议切换 MySQL 并配置 HTTPS。
