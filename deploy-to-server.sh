#!/bin/bash
# 大创训练计划管理系统 - 服务器一键部署脚本 (Linux/macOS)
# 用法: bash deploy-to-server.sh

SERVER="156.233.229.174"
PORT=22
USER="root"
PASS="2Je6mq843Y5y"
REMOTE_DIR="/opt/innovation-plan-system"
JAR_FILE="target/innovation-plan-system-0.0.1-SNAPSHOT.jar"
SERVICE_NAME="innovation"

echo ""
echo "========================================"
echo " 大创训练计划管理系统 - 服务器部署"
echo "========================================"
echo ""

if [ ! -f "$JAR_FILE" ]; then
    echo "[ERROR] 未找到 JAR 文件，请先执行: ./mvnw.cmd package -DskipTests"
    exit 1
fi

echo "[1/5] 停止旧服务..."
echo "$PASS" | ssh -o StrictHostKeyChecking=no -p $PORT $USER@$SERVER "pkill -f innovation 2>/dev/null; systemctl stop $SERVICE_NAME 2>/dev/null; echo stopped"

echo "[2/5] 创建远程目录..."
echo "$PASS" | ssh -o StrictHostKeyChecking=no -p $PORT $USER@$SERVER "mkdir -p $REMOTE_DIR"

echo "[3/5] 上传 JAR 文件 (~60MB)..."
echo "$PASS" | scp -o StrictHostKeyChecking=no -P $PORT "$JAR_FILE" "$USER@$SERVER:$REMOTE_DIR/app.jar"

echo "[4/5] 配置 systemd 服务..."
echo "$PASS" | ssh -o StrictHostKeyChecking=no -p $PORT $USER@$SERVER "cat > /etc/systemd/system/$SERVICE_NAME.service << 'EOF'
[Unit]
Description=Innovation Plan Management System
After=network.target

[Service]
Type=simple
User=root
WorkingDirectory=$REMOTE_DIR
ExecStart=/usr/bin/java -Xmx512m -Xms256m -jar $REMOTE_DIR/app.jar --server.port=8080 --server.address=0.0.0.0
Restart=on-failure
RestartSec=10

[Install]
WantedBy=multi-user.target
EOF
systemctl daemon-reload && systemctl enable $SERVICE_NAME && echo 'service configured'"

echo "[5/5] 启动服务..."
echo "$PASS" | ssh -o StrictHostKeyChecking=no -p $PORT $USER@$SERVER "systemctl start $SERVICE_NAME; sleep 8; systemctl status $SERVICE_NAME --no-pager"

echo ""
echo "========================================"
echo " 部署完成！"
echo " 访问地址: http://$SERVER:8080/"
echo " 默认账号: admin  / Init@123456"
echo "========================================"