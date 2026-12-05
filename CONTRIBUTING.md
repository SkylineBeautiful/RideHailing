# 协作规范（4 人团队）

## 1. 分支模型

| 分支 | 用途 | 谁能推 |
|---|---|---|
| `main` | 可交付版本，只接受来自 `dev` 的合并 | 平台负责人（D） |
| `dev` | 集成分支，每天 18:00 前各成员合并到此 | 全员（PR 或本地合并后推送） |
| `feature/<角色>-<模块>` | 个人开发分支，如 `feature/A-passenger-order` | 分支所有人 |
| `hotfix/<问题>` | W8 起只用于修 Bug（此阶段 `dev` 冻结新功能） | 对应模块负责人 |

命名示例：`feature/B-driver-order-status`、`feature/C-manager-price-rule`、`feature/D-gateway-auth`。

## 2. 提交信息（Conventional Commits，说明用中文）

```
<type>(<scope>): <简述>
```

- `type`：`feat` 新功能 / `fix` 修复 / `docs` 文档 / `refactor` 重构 / `test` 测试 / `chore` 构建与配置 / `style` 格式
- `scope`：模块名，如 `passenger-app`、`service-order`、`gateway`、`sql`
- 示例：`feat(service-order): 实现订单 9 状态流转校验`、`fix(api-driver): 修正位置上报的时间戳`

## 3. 合并规则

1. 合并前必须能本地启动并自测通过；不能启动的代码不进 `dev`。
2. 每日 18:00 前把当天完成的部分合回 `dev`，禁止长期悬挂的个人分支。
3. 改动涉及公共契约（接口字段、订单状态、数据库表）时，先在群里对齐，由平台负责人（D）统一修改后再合并。
4. 以下路径**只允许平台负责人（D）提交**：`backend/common/`、网关模块、`deploy/sql/`、根目录配置文件。
5. 每周五演示真实流程（乘客下单 → 司机接单 → 支付 → 后台可查），演示不通过视为当周任务未完成。

## 4. 代码归属（与分工文档一致）

| 角色 | 负责路径 | 功能点 / 接口 |
|---|---|---|
| A 乘客端 | `frontend/passenger-app/`、`backend/api-passenger/`、`service-price`、`service-map` 的乘客侧调用 | 9 个功能点 / 18 个接口 |
| B 司机端 | `frontend/driver-app/`、`backend/api-driver/`、`backend/service-driver/` | 13 个功能点 / 21 个接口 |
| C 运维端 | `frontend/manager-web/`、`backend/api-manager/` | 8 个功能点 / 35 个接口 |
| D 平台/集成 | `backend/common/`、网关、`service-order`、`service-dispatch`、`service-push`、`service-payment`、`deploy/` | 底座 + 集成 + 测试 + 部署 |

跨角色改动（如订单状态新增）由 D 出稿，A/B/C 评审通过后落地。

## 5. 硬性红线

- 数据库连接串、高德 Key、短信/支付密钥一律走 Nacos 配置或本地 `application-local.yml`，**不得硬编码、不得入库**。
- 禁止提交 `target/`、`node_modules/`、`unpackage/`、`dist/`、`.idea/` 等构建与 IDE 产物（已在 `.gitignore` 中排除）。
- 用户密码必须 BCrypt 存储，接口鉴权走 JWT + RBAC，敏感字段展示脱敏。
- 禁止直接 `git push --force` 到 `main` / `dev`。
