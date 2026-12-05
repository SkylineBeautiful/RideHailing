# frontend —— 前端三端

| 端 | 目录 | 技术栈 | 运行方式 | 端口 | 归属 | 界面数 |
|---|---|---|---|---|---|---|
| 乘客端 App | `passenger-app/` | Uni-app + Vue3 + Vuex + Axios + 高德地图 SDK | HBuilderX「运行到浏览器」/ 发行 App | 5173 | A | ~17 |
| 司机端 App | `driver-app/` | Uni-app + Vue3 + Vuex + Axios + 高德地图 SDK | HBuilderX「运行到浏览器」/ 发行 App | 5174 | B | ~12 |
| 运维端 Web | `manager-web/` | Vue3 + Vue-Router + Axios + Element Plus | `npm install` → `npm run dev` / `npm run build:prod` | 9528 | C | 8 |

## 公共约定

1. 后端统一地址走环境变量/配置文件（`.env.development` 等），不在页面里写死 `host:port`；本地默认指向网关 `http://localhost:8080`。
2. 请求封装统一处理 Token 注入、`code` 非成功码提示、401 跳登录。
3. 金额展示统一保留 2 位小数，距离保留 1 位（公里），时间用分钟。
4. 订单状态前端只做展示映射（9 种状态），展示文案以 `docs/` 需求文档 1.5.1 为准，状态值由后端下发。
5. 乘客端与司机端的实时能力统一走 SSE（`/api/connect`），不用轮询兜底实现。
6. 提交前删掉调试用的 `console.log` 与硬编码测试手机号。
