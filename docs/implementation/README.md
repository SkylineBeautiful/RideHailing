# 当前可运行原型说明

本目录记录的是已经实际跑通并部署验证的 Web 原型，课程规划中的微服务骨架仍保留在 `backend/` 下，后续可按模块逐步拆分或复用。

## 代码位置

| 内容 | 位置 |
|---|---|
| Spring Boot 后端 | `backend/ride-platform-server/` |
| Vue 3 三端 Web | `frontend/ride-platform-web/` |
| Docker/Nginx/部署脚本 | `deploy/ride-platform/` |
| OpenAPI 契约 | `contracts/openapi.yaml` |
| 运行脚本 | `scripts/ride-platform/` |
| 架构、测试、演示、用户手册 | 本目录 |

## 已实现功能

- 乘客、司机、管理员三角色登录和 JWT 权限隔离
- 城市、地点、计价规则和车辆运营配置
- 高德地图、当前位置识别、地点搜索、地标推荐和驾车路线
- 常用地点、订单创建、可解释派单和候选司机评分
- 司机接单、接驾、到达上车点、行程中、到达目的地和收款
- 司机位置上报、乘客端实时车辆位置和接驾/行程路线
- 司机接驾演示、沿路线折线行驶、订单状态时间线
- 模拟支付、行程评价、司机评分联动和安全事件处置
- 管理员订单查询、退款、CSV 导出和运营配置

## 启动

后端：

```powershell
cd backend/ride-platform-server
mvn spring-boot:run
```

前端：

```powershell
cd frontend/ride-platform-web
npm install
npm run dev
```

本地访问 `http://localhost:5173`。高德密钥放在本地 `.env` 或 `amap-runtime.env`，不得提交到 Git。

## 演示账号

| 角色 | 手机号 | 密码 |
|---|---|---|
| 乘客 | `13800000001` | `123456` |
| 司机 | `13800000002` | `123456` |
| 管理员 | `13800000000` | `123456` |

## 后续协作建议

1. 乘客端：继续完善手机端 PWA、个人中心和站内通知。
2. 司机端：完善真实 GPS 跟踪、接驾路线异常处理和司机服务统计。
3. 管理端：补趋势图、司机评分排行和运营数据导出。
4. 平台组：统一接口契约、测试数据重置、端到端测试和部署脚本。
5. 文档组：补详细设计、测试报告、演示脚本、答辩 PPT 和演示视频。
