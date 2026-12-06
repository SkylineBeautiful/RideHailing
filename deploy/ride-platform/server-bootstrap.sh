#!/usr/bin/env bash
set -euo pipefail

if [[ "${EUID}" -ne 0 ]]; then
  echo "Please run this script as root."
  exit 1
fi

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${PROJECT_ROOT}"

export DEBIAN_FRONTEND=noninteractive
apt-get update
apt-get install -y ca-certificates curl openssl

if ! command -v docker >/dev/null 2>&1; then
  apt-get install -y docker.io
fi

systemctl enable --now docker

if docker compose version >/dev/null 2>&1; then
  compose_command=(docker compose)
elif command -v docker-compose >/dev/null 2>&1; then
  compose_command=(docker-compose)
else
  apt-get install -y docker-compose
  compose_command=(docker-compose)
fi

if [[ ! -f .env ]]; then
  mysql_password="$(openssl rand -hex 16)"
  mysql_root_password="$(openssl rand -hex 16)"
  jwt_secret="$(openssl rand -hex 32)"
  cat > .env <<EOF
MYSQL_DATABASE=ride_platform
MYSQL_USERNAME=ride_app
MYSQL_PASSWORD=${mysql_password}
MYSQL_ROOT_PASSWORD=${mysql_root_password}
APP_JWT_SECRET=${jwt_secret}
AMAP_WEB_KEY=
AMAP_WEB_SECURITY_CODE=
AMAP_SERVICE_KEY=
EOF
  chmod 600 .env
  echo "Created .env with random production secrets."
fi

compose_file="deploy/docker-compose.yml"
if [[ -f artifacts/ride-platform-server.jar && -d artifacts/web ]]; then
  compose_file="deploy/docker-compose.prebuilt.yml"
fi

"${compose_command[@]}" --env-file .env -f "${compose_file}" up -d --build
"${compose_command[@]}" --env-file .env -f "${compose_file}" ps

echo "Deployment started. Open http://<public-ip>/ after the containers are healthy."

