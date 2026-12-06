# 网约车系统（实训项目）

模拟网约车平台的三端 + 微服务后端实训项目。完整业务链路：乘客下单 → 平台派单 → 司机接单 → 行程流转 → 支付结算 → 运营后台管理与异常处理。

- 依据文档：《软件需求规格说明书》V1.0、《概要设计说明书》V1.0（均存放于 `docs/`）
- 团队规模：4 人 ｜ 计划工期：9 周（W1–W7 开发，W8–W9 集成测试与缺陷修复）
- 分工与排期：见 [`docs/4人分工与工期规划.md`](docs/4人分工与工期规划.md)

## 当前可运行原型

仓库中除课程规划的多模块骨架外，还包含已经完成、可在公网运行的 Web 原型：

- 后端：`backend/ride-platform-server/`（Spring Boot 单体）
- 前端：`frontend/ride-platform-web/`（Vue 3 响应式三端 Web）
- 部署：`deploy/ride-platform/`
- 文档：`docs/implementation/`
- 接口契约：`contracts/openapi.yaml`

原型已实现三角色登录、乘客下单、高德定位与路线、楼栋/地标推荐、可解释派单、司机接单与接驾、实时位置、行程状态、模拟支付、评价、安全事件、管理员运营与 CSV 导出。

运行和协作说明见 [`docs/implementation/README.md`](docs/implementation/README.md)。

## 技术栈

| 层次 | 技术选型 |
|---|---|
| 乘客端 / 司机端 | Uni-app + Vue3 + Vuex + Axios + 高德地图 SDK（HBuilderX 运行） |
| 运维端（管理后台） | Vue3 + Vue-Router + Axios + Element Plus（VS Code 运行，端口 9528） |
| 网关与治理 | Spring Cloud Gateway、Nacos（注册 + 配置）、OpenFeign、LoadBalancer、Swagger2 |
| 后端服务 | Java 17、Spring Boot 2.4.x、Spring Cloud 2020.0.1 |
| 中间件 | MySQL 8.0、Redis 6.0（Redisson）、Kafka 3.7.2（+ Zookeeper）、Seata、Quartz |
| 部署 | Maven 打包 / npm build、Docker（可选 K8s） |

## 目录结构

```
网约车系统/
├── docs/                        项目文档（需求、概要设计、分工与工期）
├── backend/                     后端（Maven 多模块）
│   ├── api-passenger/           乘客端 Api 层
│   ├── api-driver/              司机端 Api 层
│   ├── api-manager/             运维端 Api 层
│   ├── service-passenger/       乘客中心
│   ├── service-driver/          司机中心（资质审核、接单权限、状态变更）
│   ├── service-order/           订单服务（9 状态机，核心）
│   ├── service-price/           计价中心（起步价 + 里程费 + 时长费）
│   ├── service-map/             地图服务（高德：district / 地理编码 / 路径规划）
│   ├── service-push/            消息推送（SSE：订单通知 + 司乘同显）
│   ├── service-payment/         模拟支付服务
│   ├── service-dispatch/        订单匹配（派单引擎）
│   └── common/                  公共模块（统一响应、异常、常量、工具）
├── frontend/
│   ├── passenger-app/           乘客端（Uni-app）
│   ├── driver-app/              司机端（Uni-app）
│   └── manager-web/             运维端（Vue3 + Element Plus）
├── deploy/
│   ├── sql/                     建表脚本、初始数据（DDL 唯一权威来源）
│   ├── nacos/                   Nacos 配置导出
│   └── docker-compose.yml       中间件一键启动
├── .gitignore
├── .gitattributes
├── CONTRIBUTING.md              分支、提交与协作规范
└── README.md
```

## 端口约定（开工前定死，避免冲突）

| 服务 | 端口 | 服务 | 端口 |
|---|---|---|---|
| Nacos | 8848 | api-passenger | 8081 |
| MySQL | 3306 | api-driver | 8082 |
| Redis | 6379 | api-manager | 8083 |
| Zookeeper | 2181 | service-order | 8085 |
| Kafka | 9092 | service-driver / passenger | 8086 / 8087 |
| 网关 gateway | 8080 | service-price / map / push / payment / dispatch | 8088–8092 |
| 运维端 manager-web | 9528 | 乘客端 / 司机端（H5 调试） | 5173 / 5174 |

## 快速开始

1. 启动中间件（MySQL / Redis / Nacos / Kafka + ZK）：见 `deploy/README.md`。
2. 建库并导入表结构：`deploy/sql/`。
3. 后端：`backend/` 下用 IDEA 打开 Maven 工程，先起 Nacos，再依次启动 service-* 与 api-*，最后起 gateway。
4. 前端：`frontend/passenger-app`、`frontend/driver-app` 用 HBuilderX 运行到浏览器；`frontend/manager-web` 执行 `npm install && npm run dev`。

> 具体启动参数与配置文件在 W1 由平台负责人在 `deploy/` 与各服务中补齐。

## 里程碑

| 周次 | 里程碑 |
|---|---|
| W1 | 环境与契约就绪（DDL、订单状态机、Swagger 骨架、三端脚手架） |
| W2 | 三端可登录（验证码 + JWT） |
| W3 | 城市设置 + 起终点 + 预估价格 |
| W4 | 下单派单跑通（订单走到司机接单） |
| W5 | 行程状态流转跑通（走到到达目的地） |
| W6 | 支付与结算闭环（钱包、流水、退款） |
| W7 | 30 个功能点封版 |
| W8 | 全链路 E2E 通过、缺陷收敛 |
| W9 | 验收交付（部署演练、文档、答辩） |

## 关联 GitHub 远程仓库

```bash
# 首次关联（把 <user>/<repo> 换成实际地址）
git remote add origin git@github.com:<user>/<repo>.git

# 首次推送
git push -u origin main
```

远端建仓时**不要**勾选 README / .gitignore / LICENSE，保持空仓以便直接推送本地历史。

## 协作

分支模型、提交规范、代码归属见 [`CONTRIBUTING.md`](CONTRIBUTING.md)。核心约定：`dev` 为集成分支，各成员在 `feature/<角色>-<模块>` 上开发，每天合并回 `dev`，公共模块（`common`、网关、`deploy/sql`）只由平台负责人修改。
