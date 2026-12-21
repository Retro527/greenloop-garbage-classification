# 部署到云服务器

目标：让老师在校园网和手机流量下都能打开同一个公网地址。

## 1. 服务器

- 2 核 4G / 40GB，Ubuntu 22.04 或 24.04
- 安全组只开放：22（限本人 IP）、80、443
- 不建议直接暴露 3306 / 8081

## 2. 安装 Docker

```bash
curl -fsSL https://get.docker.com | sh
sudo usermod -aG docker $USER
newgrp docker
docker compose version
```

## 3. 上传代码并启动

```bash
git clone <你的 GitHub 仓库地址> greenloop
cd greenloop/deploy
cp .env.example .env
# 修改 .env 中的数据库密码和 JWT_SECRET
docker compose up -d --build
docker compose ps
```

默认 Nginx 监听 80，反向代理到 `app:8081`。

## 4. 域名与 HTTPS

1. 域名 A 记录指向服务器公网 IP。
2. 用 certbot 申请证书：

```bash
sudo apt install certbot
sudo certbot certonly --standalone -d your-domain.com
```

3. 把证书挂载到 Nginx，增加 443 server 块，并把 80 跳转到 443。
4. `docker compose restart nginx`。

## 5. 不同网络验收

- 校园 Wi-Fi 打开 `https://your-domain.com/u/login`；
- 手机关闭 Wi-Fi，用 4G/5G 打开同一 URL；
- 让一位不在同一网络的同学打开；
- 截图要包含地址栏、手机状态栏和时间。

## 6. 运维

```bash
docker compose logs -f --tail=200 app
docker compose restart app
docker exec greenloop-mysql mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" greenloop > backup.sql
```

每天备份，保留 7 天；答辩前 48 小时不要改服务器配置。
