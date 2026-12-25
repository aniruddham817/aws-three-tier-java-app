#!/bin/bash
# Boot script for app-tier instances (Amazon Linux 2023).
# Installs Java 17, downloads the app jar from S3, and runs it as a
# systemd service so it restarts on failure and on reboot.
set -euxo pipefail

dnf install -y java-17-amazon-corretto-headless awscli

mkdir -p /opt/login-app
cd /opt/login-app

if [ -n "${app_jar_s3_uri}" ]; then
  aws s3 cp "${app_jar_s3_uri}" /opt/login-app/login-app.jar
else
  echo "app_jar_s3_uri is empty - skipping jar download (infra-only test)" >&2
  exit 0
fi

cat > /etc/systemd/system/login-app.service <<SERVICE
[Unit]
Description=Three-tier demo login app
After=network.target

[Service]
Environment=PORT=${app_port}
Environment=DEMO_USERNAME=${demo_username}
Environment=DEMO_PASSWORD=${demo_password}
Environment=DB_HOST=${db_host}
Environment=DB_NAME=${db_name}
Environment=DB_USERNAME=${db_username}
ExecStart=/usr/bin/java -jar /opt/login-app/login-app.jar
Restart=always
RestartSec=5
User=nobody

[Install]
WantedBy=multi-user.target
SERVICE

systemctl daemon-reload
systemctl enable --now login-app
