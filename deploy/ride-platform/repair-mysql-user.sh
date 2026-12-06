#!/usr/bin/env bash
set -euo pipefail

mysql_container="${1:-deploy-mysql-1}"
server_container="${2:-deploy-server-1}"

read_env() {
  local container="$1"
  local key="$2"
  docker inspect "$container" \
    --format '{{range .Config.Env}}{{println .}}{{end}}' \
    | sed -n "s/^${key}=//p" \
    | head -n 1
}

app_user="$(read_env "${server_container}" "MYSQL_USERNAME")"
app_password="$(read_env "${server_container}" "MYSQL_PASSWORD")"

if [[ -z "${app_user}" || -z "${app_password}" ]]; then
  echo "Could not read the application database credentials."
  exit 1
fi

docker exec \
  -e FIX_USER="${app_user}" \
  -e FIX_PASSWORD="${app_password}" \
  "${mysql_container}" \
  sh -lc '
    {
      printf "CREATE USER IF NOT EXISTS '\''%s'\''@'\''%%'\'' IDENTIFIED BY '\''%s'\'';\n" \
        "$FIX_USER" "$FIX_PASSWORD"
      printf "ALTER USER '\''%s'\''@'\''%%'\'' IDENTIFIED BY '\''%s'\'';\n" \
        "$FIX_USER" "$FIX_PASSWORD"
      printf "GRANT ALL PRIVILEGES ON \`%s\`.* TO '\''%s'\''@'\''%%'\'';\n" \
        "$MYSQL_DATABASE" "$FIX_USER"
      printf "FLUSH PRIVILEGES;\n"
    } | MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot
  '

echo "The application database account was synchronized with the server container."

