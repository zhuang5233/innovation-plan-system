# ================================================
# 大创训练计划管理系统 - 部署脚本
# ================================================
# 第1步：上传JAR到服务器
# 第2步：配置并启动服务
# ================================================

$ErrorActionPreference = "Continue"
$server = "156.233.229.174"
$port = 22
$user = "root"
$pass = "2Je6mq843Y5y"
$remoteDir = "/opt/innovation-plan-system"
$jarFile = "target/innovation-plan-system-0.0.1-SNAPSHOT.jar"

Write-Host "========================================" -ForegroundColor Cyan
Write-Host " 大创训练计划管理系统 - 服务器部署" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

if (-not (Test-Path $jarFile)) {
    Write-Host "[ERROR] JAR file not found. Run: .\mvnw.cmd package -DskipTests" -ForegroundColor Red
    exit 1
}

Write-Host "[Step 1] Uploading JAR file to server..." -ForegroundColor Yellow
Write-Host "  Target: $server`:$remoteDir/app.jar" -ForegroundColor Gray

$env:SSHPASS = $pass
$env:SSHOPTIONS = "-o StrictHostKeyChecking=no -o ConnectTimeout=10"
sshpass -e scp -e -P $port $jarFile "$user@$server`:$remoteDir/app.jar"
if ($LASTEXITCODE -ne 0) {
    Write-Host "[ERROR] Upload failed (is sshpass installed?)" -ForegroundColor Red
    Write-Host "  Install sshpass: choco install sshpass  OR  scoop install sshpass" -ForegroundColor Gray
    exit 1
}
Write-Host "  Upload OK" -ForegroundColor Green

Write-Host "[Step 2] Configuring and starting service..." -ForegroundColor Yellow

sshpass -e -P $port $user@$server @"
mkdir -p $remoteDir
cat > /etc/systemd/system/innovation.service << 'INNEREOF'
[Unit]
Description=Innovation Plan Management System
After=network.target

[Service]
Type=simple
User=root
WorkingDirectory=$remoteDir
ExecStart=/usr/bin/java -Xmx512m -Xms256m -jar $remoteDir/app.jar --server.port=8080 --server.address=0.0.0.0
Restart=on-failure
RestartSec=10
StandardOutput=journal
StandardError=journal

[Install]
WantedBy=multi-user.target
INNEREOF

systemctl daemon-reload
systemctl enable innovation
systemctl stop innovation 2>/dev/null
systemctl start innovation
sleep 6
systemctl status innovation --no-pager
INNEREOF

if ($LASTEXITCODE -eq 0) {
    Write-Host ""
    Write-Host "========================================" -ForegroundColor Green
    Write-Host " Deploy OK! Access: http://$server`:8080/" -ForegroundColor Cyan
    Write-Host " Login: admin / Init@123456" -ForegroundColor Gray
    Write-Host "========================================" -ForegroundColor Green
} else {
    Write-Host "[ERROR] Service setup failed" -ForegroundColor Red
}