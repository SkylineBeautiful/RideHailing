# 部署手册

## 本地开发

本地开发默认使用 H2 文件数据库，不需要安装 MySQL。

```powershell
.\scripts\run-server.ps1
```

另开终端：

```powershell
.\scripts\install-web.ps1
.\scripts\run-web.ps1
```

访问 `http://localhost:5173`。

## Docker 一键部署

部署环境需要 Docker Desktop，Linux 服务器需要 Docker Engine 和 Compose 插件。

在项目根目录创建环境文件：

```powershell
Copy-Item .env.example .env
```

打开 `.env`，至少修改：

- `MYSQL_PASSWORD`
- `MYSQL_ROOT_PASSWORD`
- `APP_JWT_SECRET`

启动：

```powershell
docker compose --env-file .env -f deploy/docker-compose.yml up -d --build
```

在全新的 Ubuntu 服务器上也可以直接执行：

```bash
sudo bash deploy/server-bootstrap.sh
```

该脚本会安装 Docker、生成本地 `.env` 随机密码并启动全部容器。

查看状态：

```powershell
docker compose --env-file .env -f deploy/docker-compose.yml ps
```

查看后端日志：

```powershell
docker compose --env-file .env -f deploy/docker-compose.yml logs -f server
```

访问：

```text
http://服务器地址/
```

停止服务：

```powershell
docker compose --env-file .env -f deploy/docker-compose.yml down
```

不要随意执行 `down -v`，该参数会删除 MySQL 数据卷。

## 首次启动

后端会执行 `schema.sql` 并自动创建：

- 管理员账号。
- 乘客账号。
- 5 名司机账号。
- 司机资料、车辆和车辆绑定。
- 上海服务城市、演示地点和计价规则。

## 部署检查

1. 首页可以打开。
2. 三种角色可以登录。
3. 新建订单后可以在管理端看到。
4. 司机接单后状态可以推进。
5. 支付后订单完成。
6. 分享页面无需登录即可打开。
7. 安全事件可以被管理员处置。

## 上线前必须修改

- 默认密码仅用于课程演示。
- `.env` 不能提交到 Git。
- JWT 密钥至少使用 32 个随机字符。
- 公网部署建议配置 HTTPS。
- 后端 `8080` 端口建议只供内部网络访问。
- 平台不接入真实支付，不得宣传为真实交易系统。

