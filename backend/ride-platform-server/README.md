# Ride Platform Server

当前实际运行的 Spring Boot 2.7.18 后端，入口源码目录为 `src/main/java`。

本地默认使用 H2，云端通过 `application-mysql.yml` 使用 MySQL 8。高德密钥通过环境变量或根目录 `.env` 注入，不应提交到仓库。

```powershell
mvn spring-boot:run
mvn test
```

当前已覆盖乘客、司机、管理员、地图、派单、订单、支付、安全、评价和运营配置。
