#!/usr/bin/env bash
set -euo pipefail

install -m 755 "$(dirname "$0")/renew-ip-cert.sh" /usr/local/sbin/ride-cert-renew
mkdir -p /var/www/certbot

cat > /etc/cron.d/ride-cert-renew <<'EOF'
SHELL=/bin/bash
PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin
17 */6 * * * root /usr/local/sbin/ride-cert-renew >> /var/log/ride-cert-renew.log 2>&1
EOF

chmod 644 /etc/cron.d/ride-cert-renew
systemctl enable --now cron
echo "Certificate renewal installed. It runs every six hours."

