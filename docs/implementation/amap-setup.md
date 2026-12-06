# 高德地图接入说明

## 需要创建的 Key

在高德开放平台应用管理中创建同一个应用：

1. `Web端（JS API）` Key：用于浏览器地图。
2. `Web服务` Key：用于后端地点搜索和驾车路线规划。

JS API Key 还需要配套的“安全密钥”。

## 服务器配置

在项目根目录 `.env` 中增加：

```text
AMAP_WEB_KEY=Web端 JS API Key
AMAP_WEB_SECURITY_CODE=JS API 安全密钥
AMAP_SERVICE_KEY=Web服务 Key
```

修改后重启：

```bash
docker compose -f deploy/docker-compose.yml up -d --force-recreate server
```

前端刷新后会通过 `/api/system/client-config` 获取公开的 JS API 配置。

## 安全要求

- Web 服务 Key 只保存在后端环境变量中。
- JS API Key 必须限制允许访问的域名或公网 IP。
- 不把 Key 写入 Git、聊天记录或截图。
- 如果 Key 泄露，立即在高德控制台删除并重建。

## 无 Key 回退

没有配置高德 Key 时：

- 系统仍然可以使用演示地点。
- 价格估算使用本地直线距离。
- 前端地图显示演示路线。

配置成功后：

- 地点输入框支持真实地址搜索。
- 路线的预计距离和时间来自高德驾车规划。
- 浏览器地图展示真实底图和路线。

