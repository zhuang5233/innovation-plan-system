#!/usr/bin/env python3
"""
大创部署 - 等待重试版
服务器可能暂时屏蔽了IP，等待后重试
"""
import paramiko, time
from pathlib import Path

SERVER, PORT, USER, PASS = "156.233.229.174", 22, "root", "2Je6mq843Y5y"
JAR_FILE = "target/innovation-plan-system-0.0.1-SNAPSHOT.jar"
REMOTE_DIR = "/opt/innovation-plan-system"

UNIT = f"""[Unit]\nDescription=Innovation Plan Management System\nAfter=network.target\n[Service]\nType=simple\nUser=root\nWorkingDirectory={REMOTE_DIR}\nExecStart=/usr/bin/java -Xmx512m -Xms256m -jar {REMOTE_DIR}/app.jar --server.port=8080 --server.address=0.0.0.0\nRestart=on-failure\nRestartSec=10\nStandardOutput=journal\nStandardError=journal\n[Install]\nWantedBy=multi-user.target\n"""

print("等待SSH冷却...")
time.sleep(60)
print("重试连接...")

def connect():
    c = paramiko.SSHClient()
    c.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    c.connect(SERVER, port=PORT, username=USER, password=PASS,
               timeout=20, banner_timeout=20, auth_timeout=20)
    return c

def cmd(c, command, timeout=60):
    _, o, e = c.exec_command(command, timeout=timeout)
    o.channel.recv_exit_status()
    return o.read().decode(errors='replace')

def chunked_upload(c, jar_path, remote_base, chunk_size=64*1024):
    import base64
    data = base64.b64encode(jar_path.read_bytes()).decode()
    n = (len(data) + chunk_size - 1) // chunk_size
    cmd(c, f"mkdir -p {remote_base} && rm -f {remote_base}/app.jar.b64")
    for i in range(0, len(data), chunk_size):
        chunk = data[i:i+chunk_size]
        pct = (i * 100) // len(data)
        sys.stdout.write(f"\r  {pct}% ({(i//chunk_size)+1}/{n})")
        sys.stdout.flush()
        safe = chunk.replace("'", "'\"'\"'")
        try:
            cmd(c, f"echo '{safe}' >> {remote_base}/app.jar.b64", timeout=30)
        except Exception:
            cmd(c, f"echo '{safe}' >> {remote_base}/app.jar.b64", timeout=30)
    print()

try:
    c = connect()
    print("连接成功!")
    print("上传JAR (64KB chunks)...")
    import sys
    chunked_upload(c, Path(JAR_FILE), REMOTE_DIR, 64*1024)
    print("解码...")
    r = cmd(c, f"cd {REMOTE_DIR} && base64 -d app.jar.b64 > app.jar && rm -f app.jar.b64 && ls -lh app.jar && echo OK")
    print(r[:200])
    if "OK" not in r: sys.exit(1)
    print("配置服务...")
    sf = c.open_sftp()
    with sf.file(f"/etc/systemd/system/innovation.service", 'w') as f:
        f.write(UNIT)
    sf.close()
    cmd(c, "systemctl daemon-reload")
    cmd(c, "systemctl enable innovation")
    cmd(c, "systemctl stop innovation 2>/dev/null; systemctl start innovation")
    import time; time.sleep(12)
    r = cmd(c, "systemctl status innovation --no-pager")
    print(r)
    print(f"\n完成! http://{SERVER}:8080/ admin/Init@123456")
    c.close()
except Exception as e:
    print(f"失败: {e}")
    print("请通过云服务商控制台手动部署")