#!/usr/bin/env bash
set -euo pipefail

docker run --rm --network host \
  -v /etc/letsencrypt:/etc/letsencrypt \
  -v /var/lib/letsencrypt:/var/lib/letsencrypt \
  -v /var/www/certbot:/var/www/certbot \
  certbot/certbot:latest renew \
  --quiet \
  --webroot \
  --webroot-path /var/www/certbot

if docker ps --format '{{.Names}}' | grep -qx 'rideprod-web-1'; then
  docker exec rideprod-web-1 nginx -s reload
fi

