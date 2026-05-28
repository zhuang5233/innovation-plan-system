#!/usr/bin/env python3
"""SSH直连 + SFTP上传JAR + BT安装 + 启动服务"""
import paramiko, time, base64
from pathlib import Path

SERVER, PORT, USER, PASS = "156.233.229.174", 22, "root", "2Je6mq843Y5y"
JAR = "target/innovation-plan-system-0.0.1-SNAPSHOT.jar"
REMOTE = "/opt/innovation-plan-system/app.jar"
BT_PWD = "ed8484bec"

def cmd(ssh_client, text, timeout=60):
    stdin, stdout, stderr = ssh_client.exec_command(text, timeout=timeout)
    stdin.channel.recv_exit_status()
    return stdout.read().decode(errors='replace')

print("连接...")
c = paramiko.SSHClient()
c.set_missing_host_key_policy(paramiko.AutoAddPolicy())
c.connect(SERVER, port=PORT, username=USER, password=PASS, timeout=30)
t = c.get_transport()
t.set_keepalive(30)
print("OK")

# 1. 检查BT
r = cmd(c, "ls /www/server/panel/BT-Panel 2>/dev/null && echo FOUND || echo NOT_FOUND").strip()
print(f"BT: {r}")

# 2. 上传JAR (base64分块)
jp = Path(JAR)
if jp.exists():
    print(f"上传JAR ({jp.stat().st_size//1024//1024}MB)...")
    data = base64.b64encode(jp.read_bytes()).decode()
    CS = 256 * 1024
    cmd(c, f"mkdir -p /opt/innovation-plan-system && rm -f /opt/innovation-plan-system/app.jar.b64")
    for i in range(0, len(data), CS):
        safe = data[i:i+CS].replace("'", "'\"'\"'")
        cmd(c, f"echo '{safe}' >> /opt/innovation-plan-system/app.jar.b64")
        pct = (i*100)//len(data)
        if pct % 10 == 0:
            print(f"  {pct}%", flush=True)
    cmd(c, f"base64 -d /opt/innovation-plan-system/app.jar.b64 > {REMOTE} && rm -f /opt/innovation-plan-system/app.jar.b64 && ls -lh {REMOTE}")
    print("JAR上传完成")
else:
    print(f"JAR不存在: {JAR}")

# 3. 配置服务
SVC = f"""[Unit]
Description=Innovation Plan System
After=network.target
[Service]
Type=simple
User=root
WorkingDirectory=/opt/innovation-plan-system
ExecStart=/usr/bin/java -Xmx512m -jar /opt/innovation-plan-system/app.jar --server.port=8080 --server.address=0.0.0.0
Restart=on-failure
RestartSec=10
StandardOutput=journal
StandardError=journal
[Install]
WantedBy=multi-user.target"""
sf = c.open_sftp()
with sf.file("/etc/systemd/system/innovation.service", "w") as f:
    f.write(SVC)
sf.close()
print("systemd配置完成")

cmd(c, "systemctl daemon-reload")
cmd(c, "systemctl enable innovation")
cmd(c, "systemctl stop innovation 2>/dev/null; systemctl start innovation")
print("服务已启动，等待15秒...")
time.sleep(15)
status = cmd(c, "systemctl status innovation --no-pager")
print(status[:500])

# 4. BT面板安装(可选)
if "NOT_FOUND" in r:
    print("安装BT面板(后台)...")
    cmd(c, f"curl -sSO https://download.bt.cn/install/install_panel.sh && nohup bash install_panel.sh {BT_PWD} > /tmp/bt.log 2>&1 &", timeout=10)

c.close()
print(f"\n访问: http://{SERVER}:8080/  admin/Init@123456")
