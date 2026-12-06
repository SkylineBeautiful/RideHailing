# 订单状态机

订单状态只能由后端服务按允许的转换修改。

```text
CREATED
  -> DISPATCHING
  -> ACCEPTED
  -> PICKUP_ARRIVED
  -> IN_TRIP
  -> DROPOFF_ARRIVED
  -> PENDING_PAYMENT
  -> PAID
  -> COMPLETED
```

| 操作 | 操作者 | 来源状态 | 目标状态 |
|---|---|---|---|
| 创建订单 | 乘客 | CREATED | DISPATCHING |
| 司机接单 | 司机 | DISPATCHING | ACCEPTED |
| 到达上车点 | 司机 | ACCEPTED | PICKUP_ARRIVED |
| 开始行程 | 司机 | PICKUP_ARRIVED | IN_TRIP |
| 到达终点 | 司机 | IN_TRIP | DROPOFF_ARRIVED |
| 发起收款 | 司机 | DROPOFF_ARRIVED | PENDING_PAYMENT |
| 完成支付 | 乘客 | PENDING_PAYMENT | PAID |
| 完成订单 | 系统 | PAID | COMPLETED |
| 取消订单 | 乘客 | CREATED / DISPATCHING / ACCEPTED | CANCELED |

每次状态变化记录旧状态、新状态、操作者、操作时间和原因。
接单、支付和退款请求必须使用幂等键，重复请求不能产生重复业务记录。

