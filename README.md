# waybill-tracker 运单追踪系统

与 `ai-ordering-agent` 同级的独立项目，提供**客户查货前台**与**运单管理后台**。支持本地 Docker MySQL 开发，以及阿里云 **ECS + RDS + 域名 + HTTPS** 公网部署。

---

## 功能

### 客户查货（前台）

- 输入运单号查询
- 展示发货地 / 目的地、当前状态（已揽收 / 运输中 / 已签收）
- 时间轴式物流轨迹
- 响应式布局，支持电脑与手机

### 管理后台

- 管理员登录（账号 + 密码 + 图形验证码）
- 运单列表、新建、编辑、删除
- 运单字段：运单号、寄件人/收件人及电话、始发地/目的地、状态
- 支持手动录入多条轨迹节点（时间 + 地点 + 备注）

---

## 技术栈

| 层级 | 技术 |
|------|------|
| 运行时 | Java 21 |
| 框架 | Spring Boot 3.2、Spring MVC、Spring Security |
| 视图 | Thymeleaf |
| 持久化 | Spring Data JPA、MySQL 8 |
| 本地数据库 | Docker Compose（可选） |
| 生产部署 | 阿里云 ECS、RDS、云解析 DNS、SSL 证书、Nginx |

---

## 系统架构

### 逻辑架构

```text
┌─────────────┐     HTTPS      ┌──────────────────────────────────┐
│  浏览器用户   │ ──────────────► │  ECS：Nginx (:80 / :443)          │
│  客户 / 管理员 │                 │    └─ 反代 → Spring Boot (:8090) │
└─────────────┘                 └───────────────┬──────────────────┘
                                                │ JDBC（内网）
                                                ▼
                                ┌──────────────────────────────────┐
                                │  RDS MySQL 8（库 waybill）        │
                                │  表：waybill / tracking_node /    │
                                │       admin_user                 │
                                └──────────────────────────────────┘
```

### 应用内分层

```text
controller/     PublicController（前台查货）
                AdminWaybillController、AdminAuthController、CaptchaController
service/        WaybillService、CaptchaService
security/       SecurityConfig、CaptchaAuthenticationFilter、AdminUserDetailsService
entity/         Waybill、TrackingNode、AdminUser、WaybillStatus
config/         DataInitializer（首次启动写入演示数据与默认管理员）
repository/     Spring Data JPA
templates/      Thymeleaf 页面
static/         CSS、JS（含 captcha.js 拉取 /captcha JSON）
```

### 请求路径（摘要）

| 路径 | 说明 |
|------|------|
| `/` | 客户查货页 |
| `/track` | 查询运单 |
| `/admin/login` | 后台登录 |
| `/admin/waybills` | 运单管理（需登录） |
| `/captcha` | 验证码 JSON（`token` + Base64 图片） |
| `/css/**`、`/js/**` | 静态资源 |

数据库表结构见 [docs/schema.sql](docs/schema.sql)。

---

## 目录结构

```text
waybill-tracker/
├── docker-compose.yml          # 本地 MySQL
├── docs/
│   ├── DEPLOY-ALIYUN.md        # 阿里云逐步部署手册
│   └── schema.sql              # MySQL 建表脚本
├── src/main/java/com/ximalaya/waybill/
│   ├── controller/
│   ├── entity/
│   ├── service/
│   ├── security/
│   └── config/
├── src/main/resources/
│   ├── application.yml           # 默认配置（本地 MySQL）
│   ├── application-prod.yml    # 生产：validate、模板缓存、反代头
│   ├── templates/
│   └── static/
└── pom.xml
```

---

## 本地开发

### 1. 启动 MySQL

```bash
docker compose up -d
```

默认库 `waybill`，用户/密码 `waybill`（仅用于本机，勿用于生产）。

### 2. 启动应用

```bash
mvn spring-boot:run
```

| 页面 | 地址 |
|------|------|
| 客户查货 | http://localhost:8090/ |
| 管理后台 | http://localhost:8090/admin/login |

### 默认账号（本地演示）

| 账号 | 密码 |
|------|------|
| admin | admin123 |

演示运单号：`WB20250529001`（空库首次启动自动插入）。

### 打包

```bash
mvn -DskipTests package
```

产物：`target/waybill-tracker-1.0.0-SNAPSHOT.jar`

---

## 配置说明

### 环境变量（生产推荐）

| 变量 | 说明 |
|------|------|
| `SPRING_PROFILES_ACTIVE` | `prod` 启用 `application-prod.yml` |
| `SPRING_DATASOURCE_URL` | RDS **内网** JDBC URL |
| `SPRING_DATASOURCE_USERNAME` | 数据库用户 |
| `SPRING_DATASOURCE_PASSWORD` | 数据库密码（勿提交 Git） |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | 首次上线可临时 `update` 建表，稳定后删除，改用 `validate` |
| `SERVER_PORT` | 默认 `8090` |

### `env` 文件注意（实践总结）

- **systemd** 的 `EnvironmentFile`：URL **不要**加引号；`&` 在单行内由 systemd 原样读取。
- **手动** `source env` 再启动：JDBC URL 必须用 **单引号** 包住整段，否则 bash 会把 `&` 当成后台命令，导致连错库或 `Connection refused`。

示例（占位符请替换，勿提交真实密码）：

```bash
SPRING_PROFILES_ACTIVE=prod
SPRING_JPA_HIBERNATE_DDL_AUTO=update
SPRING_DATASOURCE_URL=jdbc:mysql://<RDS内网地址>:3306/waybill?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false
SPRING_DATASOURCE_USERNAME=waybill
SPRING_DATASOURCE_PASSWORD=<你的强密码>
SERVER_PORT=8090
```

---

## 阿里云部署实践总结

以下为实际公网落地时的推荐顺序与踩坑要点（IP、RDS 主机名、密码等均使用占位符，详见 [docs/DEPLOY-ALIYUN.md](docs/DEPLOY-ALIYUN.md) 获取逐步操作）。

### 资源与链路

| 资源 | 用途 |
|------|------|
| **ECS** | JDK 21、Spring Boot JAR、Nginx |
| **RDS MySQL 8** | 业务库 `waybill`，仅内网访问 |
| **域名 + 云解析** | 如 `www.<你的域名>` → ECS 公网 IP |
| **免费 DV 证书** | 绑定 `www` 主机名，Nginx 终结 HTTPS |

```text
用户 → https://www.<域名> → Nginx:443 → 127.0.0.1:8090 → RDS 内网:3306
```

### 推荐步骤（ checklist ）

1. **RDS**：建库 `waybill`、账号授权；白名单仅 ECS **私网 IP**；应用使用 **内网连接地址**（形如 `rm-xxxxx.mysql.rds.aliyuncs.com`，勿重复后缀）。
2. **ECS**：安装 JDK 21、Nginx；目录 `/opt/waybill-tracker/` 放置 JAR 与 `env`；`systemd` 托管应用。
3. **首次启动**：`SPRING_JPA_HIBERNATE_DDL_AUTO=update` 建表；成功后删除该行，仅保留 `prod` + `validate`。
4. **域名**：注册商 DNS 改为阿里云 `dns25/26.hichina.com`；云解析添加 `www` → A → `<ECS公网IP>`。
5. **SSL**：DNS TXT 验证（主机记录一般为 `_pki-validation.www`）；签发后下载 Nginx 证书。
6. **安全组**：入方向放行 **80、443**；**不要**对公网开放 3306、8090。
7. **Nginx**：80 跳转 443，反代 `http://127.0.0.1:8090`，设置 `X-Forwarded-Proto`。
8. **安全**：修改默认 `admin` 密码；`env` 权限 `600`；勿将密码写入仓库。

### 常见问题（实践踩坑）

| 现象 | 原因与处理 |
|------|------------|
| `Connection refused` 连数据库 | 未加载 `env` 连了 `localhost`；或 JDBC 主机名写错（如域名重复后缀） |
| `env` 中 `&` 被 shell 拆开 | 手动启动时 URL 用单引号；见上方配置说明 |
| `telnet` RDS 通、Java 不通 | 同上，或 systemd 未配置 `EnvironmentFile` |
| `ping` / `dig` 不通 | NS 未改到阿里云；或拨测用了错误主机名（应用 `www.<域名>`） |
| 证书「未检测到 DNS」 | 公网递归 DNS 未生效前多等一会；TXT 主机记录用 `_pki-validation.www` |
| `curl` 80/443 超时 | 安全组未放行 80/443 |
| `HTTP 502` | Java 未启动或 8090 无进程；`systemctl status waybill-tracker` |
| `Port 8090 already in use` | 手动 `java -jar` 与 systemd 重复，kill 旧进程后只保留 systemd |
| 验证码「加载失败」 | `/captcha` 需 Security 放行；Linux 可 `yum install fontconfig dejavu-sans-fonts`；部署含 Security 修复的 JAR |

### SSH 与发布

- ECS 常用密钥登录：`scp -i <密钥.pem> target/*.jar root@<ECS公网IP>:/opt/waybill-tracker/app.jar`
- 更新：`systemctl restart waybill-tracker`

---

## 文档索引

| 文档 | 内容 |
|------|------|
| [docs/DEPLOY-ALIYUN.md](docs/DEPLOY-ALIYUN.md) | 从 RDS、ECS、DNS、证书到 Nginx 的完整步骤 |
| [docs/schema.sql](docs/schema.sql) | MySQL 建表 SQL |

---

## 许可证

本项目为内部/学习用途，部署时请遵守域名备案与云平台安全规范。
