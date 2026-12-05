# backend —— 后端（Maven 多模块 / Spring Cloud 微服务）

分层：`gateway`（网关） → `api-*`（终端 Api 层，负责参数校验与聚合） → `service-*`（业务层） → `common`（公共能力）。
技术栈：Java 17、Spring Boot 2.4.x、Spring Cloud 2020.0.1、Nacos、OpenFeign、Gateway、Swagger2、MyBatis/MyBatis-Plus、MySQL 8.0、Redis + Redisson、Kafka、Seata、Quartz。

## 模块清单

| 模块 | 职责 | 端口 | 归属 | 主要接口前缀 |
|---|---|---|---|---|
| `common` | 统一响应（code/msg/data）、全局异常、状态枚举、工具类、JWT 工具 | — | D | — |
| `gateway` | 路由、JWT 鉴权、限流、跨域 | 8080 | D | `/api/**`、`/dev-api/**` |
| `api-passenger` | 乘客端 Api 层 | 8081 | A | `/api/**`（乘客侧 18 个接口） |
| `api-driver` | 司机端 Api 层 | 8082 | B | `/api/**`（司机侧 21 个接口） |
| `api-manager` | 运维端 Api 层 | 8083 | C | `/dev-api/**`（35 个接口） |
| `service-passenger` | 乘客中心：注册登录、资料、城市设置 | 8087 | A | — |
| `service-driver` | 司机中心：资质审核、接单权限、车辆绑定、位置、钱包流水 | 8086 | B / D | — |
| `service-order` | 订单服务：9 状态机、订单查询、状态流转 | 8085 | D | — |
| `service-price` | 计价中心：起步价 + 里程费 + 时长费，预估与结算 | 8088 | A / D | — |
| `service-map` | 地图服务：高德 district、地理编码、路径规划、轨迹 | 8089 | A / D | — |
| `service-push` | 消息推送：SSE 订单通知、司乘同显 | 8090 | D | `/api/connect`、`/api/close`、`/api/push` |
| `service-payment` | 模拟支付：支付、退款、支付设置 | 8091 | D / C | — |
| `service-dispatch` | 派单引擎：距离优先/评分/负载均衡策略 | 8092 | D | — |

## 开发约定

1. 订单状态枚举、订单表、钱包/流水表定义在 `common` 与 `service-order`，其他模块只引用，不复制常量。
2. 所有接口返回统一包装 `{ code, msg, data }`，异常由 `common` 全局处理，禁止在 Controller 里 try-catch 后返回自定义结构。
3. 配置分环境：`application.yml`（公共）+ `application-local.yml`（本地，**不入库**）+ Nacos 配置中心（敏感项）。
4. 每个服务自带 `README.md` 说明职责与启动依赖；新增服务需在 `README.md` 与本表登记端口。

## 启动顺序

Nacos → MySQL/Redis/Kafka(+ZK) → `service-*`（可任意顺序） → `api-*` → `gateway` → 前端。
