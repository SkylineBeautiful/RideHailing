# deploy —— 环境与部署

中间件与版本（来自需求文档 2.4.2）：MySQL 8.0、Redis 6.0、Nacos 2021.1（部署用 2.2.3 standalone 即可）、Kafka 3.7.2 + Zookeeper、Seata（可选）、JDK 17、Node.js 16.x。

```
deploy/
├── sql/
│   ├── 01-schema.sql      建库建表（D 维护，唯一权威）
│   └── 02-init-data.sql   初始数据：管理员账号、已开通城市与计价规则、用户指南样例
├── nacos/                 Nacos 配置导出（各服务 dataId：<service>-<profile>.yml）
├── docker-compose.yml     中间件一键启动（MySQL / Redis / Nacos / Kafka / ZK）
└── README.md
```

## 启动顺序（严格按此，否则服务注册不上）

1. **MySQL** → 建库 + 导入 `sql/01-schema.sql`、`sql/02-init-data.sql`
2. **Redis** → `redis-cli ping` 返回 `PONG` 即正常
3. **Zookeeper** → **Kafka**（Kafka 依赖 ZK，先 ZK 后 Kafka）
4. **Nacos** → Windows：`startup.cmd -m standalone`；Linux：`sh startup.sh -m standalone`；访问 `http://localhost:8848/nacos`，默认 `nacos/nacos`
5. 后端 `service-*` → `api-*` → `gateway`
6. 前端：乘客端/司机端 HBuilderX 运行，运维端 `npm run dev`（默认 9528）

## sql 目录规范

- 文件命名 `NN-说明.sql`，按序号执行，**不允许修改已合并的历史脚本**；变更用新增脚本 `03-xxx.sql` 追加。
- 所有表统一带 `id`（bigint 自增或雪花）、`create_time`、`update_time`、逻辑删除字段（如需要）与必要索引。
- 订单状态、订单取消原因等枚举值与后端 `common` 中的常量类保持一致，改一处。

## 配置与密钥

- 数据库连接、Redis/Kafka 地址、高德 Key、短信与支付参数一律放 Nacos 配置中心或本地 `application-local.yml`（`.gitignore` 已排除）。
- **禁止**把 Key、密码提交到仓库；如果不慎提交，立即更换 Key 并清理历史。
- 高德 Key 需提前申请（Web 服务 Key + Web 端 JS Key 各一个，另申请 1 个备用），配额受限时前端降级为「手动输入地址 + 直线距离估算」。

## 常见问题

| 现象 | 原因 / 处理 |
|---|---|
| Nacos 起不来 | 端口 8848 被占（`netstat -ano` 查 PID）；或集群模式误启动，确认带 `-m standalone` |
| Kafka 起不来 | ZK 未启动，或 `server.properties` 的 `log.dirs` 路径含中文/无权限 |
| 服务注册不上 | Nacos 地址写了 `localhost` 而服务在容器内；改宿主机 IP 或统一容器网络 |
| 中文乱码 | MySQL `utf8mb4` + 连接串 `characterEncoding=utf8`；SQL 文件用 UTF-8 无 BOM |
| 前端打包后接口 404 | `npm run build:prod` 后代理失效，需 Nginx 转发到网关 8080 |
