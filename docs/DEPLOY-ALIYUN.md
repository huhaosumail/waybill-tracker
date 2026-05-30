# 阿里云部署手册（ECS + RDS + 域名）

你已购买 **ECS、RDS、域名** 时，按本文从控制台配置到 `https://你的域名` 可访问。示例域名用 `track.example.com`，请替换成自己的。

---

## 0. 上线前检查（很重要）

| 检查项 | 要求 |
|--------|------|
| **地域** | ECS 与 RDS **同一地域**（如华东1-杭州） |
| **网络** | RDS 与 ECS 最好在 **同一 VPC**；应用连接 RDS 用 **内网地址**，不要用公网地址 |
| **备案** | 域名解析到**大陆 ECS** 且对外提供 Web 服务，通常需完成 **ICP 备案**；未备案可能无法访问或无法申请 SSL |
| **系统** | ECS 推荐 **Alibaba Cloud Linux 3** 或 **Ubuntu 22.04**；需能安装 **JDK 21** |

记下三个信息，后面会反复用到：

- ECS **公网 IP**（例如 `47.96.xxx.xxx`）
- ECS **私网 IP**（例如 `172.16.0.10`）——填 RDS 白名单用
- RDS **内网连接地址**（形如 `rm-xxxxx.mysql.rds.aliyuncs.com`）

---

## 一、配置 RDS MySQL

登录 [阿里云 RDS 控制台](https://rdsnext.console.aliyun.com/) → 进入你的 MySQL 实例。

### 1.1 创建数据库

1. 左侧 **数据库管理** → **创建数据库**
2. 数据库名：`waybill`
3. 字符集：`utf8mb4`
4. 授权账号：可先不绑，下一步建账号再授权

### 1.2 创建账号并授权

1. **账号管理** → **创建账号**
2. 账号名：如 `waybill`（自定义即可）
3. 密码：强密码（记下来，只放服务器环境变量，不要写进 Git）
4. 授权数据库：选中 `waybill`，权限 **读写（DDL）**（首次启动需要建表）

### 1.3 白名单（只允许 ECS 访问）

1. **白名单与安全组** → **白名单**
2. 新增：填入 ECS 的 **私网 IP**（如 `172.16.0.10`），或同一 VPC 可填网段
3. **不要**添加 `0.0.0.0/0`

### 1.4 获取内网地址

实例详情页 → **数据库连接** → 复制 **内网地址** 与端口（默认 `3306`）。

JDBC 示例（把地址和密码换成你的）：

```text
jdbc:mysql://rm-xxxxx.mysql.rds.aliyuncs.com:3306/waybill?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false
```

> 同 VPC 内网连接一般可 `useSSL=false`；若驱动报 SSL 相关错误再改为 `useSSL=true`。

### 1.5 验证 RDS（在 ECS 上测，第二节装完 ECS 后再做）

```bash
mysql -h rm-xxxxx.mysql.rds.aliyuncs.com -P 3306 -u waybill -p waybill
```

能登录即表示白名单与账号正确。

---

## 二、配置 ECS

### 2.1 安全组

ECS 控制台 → 实例 → **安全组** → **入方向** 建议：

| 端口 | 来源 | 用途 |
|------|------|------|
| 22 | 你的办公网 IP | SSH（不要用 0.0.0.0/0 长期开放） |
| 80 | 0.0.0.0/0 | HTTP（跳转到 HTTPS） |
| 443 | 0.0.0.0/0 | HTTPS |

**不要**对公网开放 **8090**、**3306**。应用只监听本机，由 Nginx 反代。

### 2.2 SSH 登录

```bash
ssh root@你的ECS公网IP
# 或 ssh ecs-user@...（视镜像默认用户而定）
```

### 2.3 安装 JDK 21

**Alibaba Cloud Linux 3 / CentOS 系：**

```bash
sudo yum install -y java-21-openjdk java-21-openjdk-devel
java -version   # 应显示 21
```

**Ubuntu：**

```bash
sudo apt update
sudo apt install -y openjdk-21-jdk
java -version
```

### 2.4 安装 Nginx

```bash
# Alibaba Cloud Linux / CentOS
sudo yum install -y nginx
sudo systemctl enable nginx

# Ubuntu
sudo apt install -y nginx
sudo systemctl enable nginx
```

### 2.5 创建应用目录

```bash
sudo mkdir -p /opt/waybill-tracker
sudo chown $USER:$USER /opt/waybill-tracker
```

---

## 三、本地打包并上传 JAR

在你**开发机**（已安装 Maven、JDK 21）上：

```bash
cd waybill-tracker
mvn -DskipTests package
```

产物：`target/waybill-tracker-1.0.0-SNAPSHOT.jar`

上传到 ECS：

```bash
scp target/waybill-tracker-1.0.0-SNAPSHOT.jar root@你的ECS公网IP:/opt/waybill-tracker/app.jar
```

---

## 四、首次启动应用（建表 + 演示数据）

在 ECS 上创建环境变量文件（权限仅 root 可读）：

```bash
sudo tee /opt/waybill-tracker/env <<'EOF'
SPRING_PROFILES_ACTIVE=prod
# 首次上线：允许自动建表（只需第一次）
SPRING_JPA_HIBERNATE_DDL_AUTO=update
SPRING_DATASOURCE_URL=jdbc:mysql://rm-xxxxx.mysql.rds.aliyuncs.com:3306/waybill?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false
SPRING_DATASOURCE_USERNAME=waybill
SPRING_DATASOURCE_PASSWORD=这里填RDS密码
SERVER_PORT=8090
EOF
sudo chmod 600 /opt/waybill-tracker/env
```

> **说明**：`application-prod.yml` 默认 `ddl-auto=validate`，首次没有表会启动失败。所以第一次用环境变量 `SPRING_JPA_HIBERNATE_DDL_AUTO=update` 覆盖。  
> 启动成功、确认能登录后台后，编辑 `env`，**删掉** `SPRING_JPA_HIBERNATE_DDL_AUTO=update` 这一行，再重启服务（之后只靠 `validate`，防止误改表结构）。

手动试跑：

```bash
cd /opt/waybill-tracker
set -a && source ./env && set +a
java -jar app.jar
```

另开终端测试本机：

```bash
curl -I http://127.0.0.1:8090/
```

看到 `HTTP/1.1 200` 或 `302` 即可 `Ctrl+C` 停掉，改用上节的 systemd。

### 4.1 配置 systemd 常驻

```bash
sudo tee /etc/systemd/system/waybill-tracker.service <<'EOF'
[Unit]
Description=Waybill Tracker
After=network.target

[Service]
Type=simple
User=root
WorkingDirectory=/opt/waybill-tracker
EnvironmentFile=/opt/waybill-tracker/env
ExecStart=/usr/bin/java -jar /opt/waybill-tracker/app.jar
Restart=on-failure
RestartSec=5

[Install]
WantedBy=multi-user.target
EOF

sudo systemctl daemon-reload
sudo systemctl enable waybill-tracker
sudo systemctl start waybill-tracker
sudo systemctl status waybill-tracker
```

查看日志：

```bash
journalctl -u waybill-tracker -f
```

---

## 五、域名解析

登录 [云解析 DNS](https://dns.console.aliyun.com/) → 你的域名 → **解析设置** → **添加记录**：

| 记录类型 | 主机记录 | 记录值 | TTL |
|----------|----------|--------|-----|
| A | `www` 或 `@` 或 `track` | ECS **公网 IP** | 10 分钟 |

示例：主机记录 `track` → 访问地址为 `track.example.com`。

等待几分钟生效：

```bash
ping track.example.com
```

应解析到 ECS 公网 IP。

> **备案**：若域名未备案，部分省份/运营商可能拦截 80/443。请在阿里云 **ICP 备案** 完成后再对外推广。

---

## 六、Nginx 反向代理 + HTTPS

### 方案 A：阿里云免费 SSL（适合已备案域名）

1. [数字证书管理服务](https://yundun.console.aliyun.com/?p=cas) → **免费证书** → 申请 DV 单域名证书（域名填 `track.example.com`）
2. 按指引完成 DNS 验证，签发后 **下载 Nginx 格式** 证书
3. 上传到 ECS，例如：

```bash
sudo mkdir -p /etc/nginx/ssl/track.example.com
# 将 .pem 与 .key 放到该目录，名称下文配置会用到
```

Nginx 配置：

```bash
sudo tee /etc/nginx/conf.d/waybill-tracker.conf <<'EOF'
server {
    listen 80;
    server_name track.example.com;
    return 301 https://$host$request_uri;
}

server {
    listen 443 ssl http2;
    server_name track.example.com;

    ssl_certificate     /etc/nginx/ssl/track.example.com/xxx.pem;
    ssl_certificate_key /etc/nginx/ssl/track.example.com/xxx.key;

    location / {
        proxy_pass http://127.0.0.1:8090;
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
EOF
```

把 `ssl_certificate` / `ssl_certificate_key` 路径改成你上传的真实文件名。

### 方案 B：Let's Encrypt（Certbot，域名需可从公网访问 80 端口）

```bash
# Ubuntu 示例
sudo apt install -y certbot python3-certbot-nginx
sudo certbot --nginx -d track.example.com
```

Certbot 会自动改 Nginx 并配置 HTTPS。

### 启用 Nginx

```bash
sudo nginx -t
sudo systemctl reload nginx
```

---

## 七、公网验收

浏览器访问：

| 页面 | URL |
|------|-----|
| 客户查货 | `https://track.example.com/` |
| 管理后台 | `https://track.example.com/admin/login` |

默认账号（**上线后务必改密码**）：

- 用户：`admin`
- 密码：`admin123`

演示运单号：`WB20250529001`

命令行抽查：

```bash
curl -I https://track.example.com/
curl -I https://track.example.com/admin/login
```

---

## 八、上线后安全（必做）

1. **改管理员密码**：登录后台后尽快修改；或进 RDS 把 `admin_user` 表里密码改为新 BCrypt（需工具生成）。
2. **去掉建表覆盖**：编辑 `/opt/waybill-tracker/env`，删除 `SPRING_JPA_HIBERNATE_DDL_AUTO=update`，执行 `sudo systemctl restart waybill-tracker`。
3. **RDS**：定期自动备份；白名单仅 ECS 私网 IP。
4. **SSH**：22 端口仅允许固定 IP；可考虑改用密钥登录、禁用密码。
5. **证书**：免费证书约 90 天，设置续期提醒或开启自动续期。

---

## 九、常见问题

### `env` 里 JDBC 的 `&` 被 shell 截断

手动执行 `source ./env` 时，URL 必须用**单引号**：

```bash
SPRING_DATASOURCE_URL='jdbc:mysql://rm-xxxxx.mysql.rds.aliyuncs.com:3306/waybill?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false'
```

否则 bash 会把 `&` 当后台任务，应用仍连 `localhost`，日志可能出现 `[n]+ Done serverTimezone=...`。**systemd** 的 `EnvironmentFile` 则不要加引号。

### 验证码不显示

1. 浏览器访问 `https://www.<域名>/captcha` 应返回 JSON（含 `token`、`image`）。
2. 确认 Security 已放行 `/captcha`（见项目 `SecurityConfig`）。
3. ECS 可安装字体：`yum install -y fontconfig dejavu-sans-fonts`。

### 应用启动报 `Communications link failure`

- RDS 白名单是否包含 ECS **私网 IP**
- JDBC 是否用的 **内网地址**
- 账号密码、库名 `waybill` 是否正确

### 启动报 `Schema-validation: missing table`

- 首次未用 `SPRING_JPA_HIBERNATE_DDL_AUTO=update` 建表；按第四节先 update 启动一次

### 能打开首页，登录后台跳转到 `http://IP:8090`

- 确认已启用 `application-prod.yml` 中的 `forward-headers-strategy: framework`
- Nginx 是否设置了 `X-Forwarded-Proto $scheme`

### 域名无法访问 / 备案拦截

- 大陆 ECS + 域名需 **ICP 备案** 通过后再测 80/443

### 502 Bad Gateway

- `systemctl status waybill-tracker` 看 Java 是否在跑
- `curl http://127.0.0.1:8090/` 在 ECS 本机是否通

---

## 十、架构示意

```text
用户浏览器
    │  HTTPS :443
    ▼
┌─────────────┐
│  ECS        │
│  Nginx ─────┼──► http://127.0.0.1:8090  Spring Boot (JAR)
└──────┬──────┘
       │ 内网 :3306
       ▼
┌─────────────┐
│  RDS MySQL  │  库 waybill
└─────────────┘
```

---

## 十一、后续发版

开发机重新打包上传后：

```bash
scp target/waybill-tracker-1.0.0-SNAPSHOT.jar root@ECS公网IP:/opt/waybill-tracker/app.jar
ssh root@ECS公网IP 'sudo systemctl restart waybill-tracker'
```

数据库表结构若变更，需自行写 SQL 或使用迁移工具；生产环境不要使用 `ddl-auto=update` 长期运行。
