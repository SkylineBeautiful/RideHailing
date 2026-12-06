# 华为云部署记录

## 部署环境

- 云服务：华为云 Flexus 应用服务器 L 实例
- 区域：华北-北京四
- 公网 IP：116.205.103.185
- 操作系统：Ubuntu 22.04.5 LTS
- CPU/内存：2 核 4G
- 系统盘：50GB
- 带宽：3Mbps
- 流量包：400GB/月
- 使用代金券：100 元体验券
- 实际支付：0 元

## 软件环境

- Docker 29.1.3
- Docker Compose v2
- MySQL 8.0
- Spring Boot 2.7.18
- Nginx

## 运行结构

```text
公网 80
→ Nginx / Vue
→ Spring Boot /api
→ MySQL 8
```

MySQL 和 Spring Boot 的内部端口没有向公网开放。安全组只放行 SSH、HTTP 和 HTTPS。

## 当前公网验证

```text
http://116.205.103.185/
http://116.205.103.185/login
http://116.205.103.185/api/system/health
```

已验证：

- 首页正常加载。
- API 健康检查返回 `UP`。
- 三个演示角色可以登录。
- 乘客、司机、管理员的完整订单流程正常。

## 运维命令

```bash
cd /root/ride-platform
docker compose -f deploy/docker-compose.yml ps
docker compose -f deploy/docker-compose.yml logs --tail=100 server
docker compose -f deploy/docker-compose.yml restart server
```

数据库数据位于 Docker 卷 `deploy_mysql_data`。不要执行 `docker compose down -v`。

