#!/usr/bin/env python3
"""
大创训练计划管理系统 - 最终部署脚本 v5
SSH chunked base64 传输 (1MB chunks, 自动重连)
"""
import os, sys, time, base64, paramiko
from pathlib import Path

JAR_FILE = "target/innovation-plan-system-0.0.1-SNAPSHOT.jar"
SERVER = "156.233.229.174"
PORT = 22
USER = "root"
PASS = "2Je6mq843Y5y"
REMOTE_DIR = "/opt/innovation-plan-system"
SERVICE_NAME = "innovation"
CHUNK = 512 * 1024  # 512KB per chunk

UNIT = f"""[Unit]
Description=Innovation Plan Management System
After=network.target
[Service]
Type=simple
User=root
WorkingDirectory={REMOTE_DIR}
ExecStart=/usr/bin/java -Xmx512m -Xms256m -jar {REMOTE_DIR}/app.jar --server.port=8080 --server.address=0.0.0.0
Restart=on-failure
RestartSec=10
StandardOutput=journal
StandardError=journal
[Install]
WantedBy=multi-user.target
"""

def connect():
    c = paramiko.SSHClient()
    c.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    c.connect(SERVER, port=PORT, username=USER, password=PASS,
               timeout=30, banner_timeout=30, auth_timeout=30)
    t = c.get_transport()
    t.set_keepalive(10)
    return c

def cmd(c, command, timeout=120):
    _, o, e = c.exec_command(command, timeout=timeout)
    o.channel.recv_exit_status()
    return o.read().decode(errors='replace'), e.read().decode(errors='replace')

def main():
    print("\n========================================")
    print(" 大创训练计划管理系统 - 最终部署 v5")
    print("========================================\n")

    jar_path = Path(JAR_FILE)
    if not jar_path.exists():
        print("[ERROR] JAR not found."); sys.exit(1)
    print(f"[INFO] JAR: {jar_path.stat().st_size/(1024**2):.1f} MB\n")

    print("[Step 1] 连接服务器...")
    try:
        c = connect()
        print("  连接成功")
    except Exception as e:
        print(f"[ERROR] {e}"); sys.exit(1)

    print("[Step 2] Base64编码...")
    data = base64.b64encode(jar_path.read_bytes()).decode()
    n_chunks = (len(data) + CHUNK - 1) // CHUNK
    print(f"  {len(data):,} chars -> {n_chunks} chunks @ {CHUNK:,} bytes\n")

    print("[Step 3] 上传 chunks...")
    cmd(c, f"mkdir -p {REMOTE_DIR} && rm -f {REMOTE_DIR}/app.jar.b64")

    i = 0
    errors = 0
    while i < len(data):
        chunk = data[i:i+CHUNK]
        pct = (i * 100) // len(data)
        n = i // CHUNK + 1
        sys.stdout.write(f"\r  {pct:3d}% ({n}/{n_chunks}) errors:{errors}   ")
        sys.stdout.flush()

        safe = chunk.replace("'", "'\"'\"'")
        try:
            cmd(c, f"echo '{safe}' >> {REMOTE_DIR}/app.jar.b64", timeout=30)
            i += CHUNK
        except Exception as e:
            errors += 1
            print(f"\n  重连 ({errors})...")
            try:
                c = connect()
            except:
                pass
    print(f"\r  100% ({n_chunks}/{n_chunks}) done ({errors} reconnects)")

    print("\n[Step 4] 解码JAR...")
    r, e = cmd(c,
        f"cd {REMOTE_DIR} && base64 -d app.jar.b64 > app.jar && rm -f app.jar.b64"
        f" && ls -lh app.jar && echo OK || echo FAIL",
        timeout=300)
    print(f"  {r.strip()[:200]}")
    if "OK" not in r:
        if e: print(f"  ERR: {e[:200]}")
        c.close(); sys.exit(1)

    print("[Step 5] systemd服务...")
    sf = c.open_sftp()
    with sf.file(f"/etc/systemd/system/{SERVICE_NAME}.service", 'w') as f:
        f.write(UNIT)
    sf.close()

    cmd(c, "systemctl daemon-reload")
    cmd(c, f"systemctl enable {SERVICE_NAME}")
    cmd(c, f"systemctl stop {SERVICE_NAME} 2>/dev/null")
    cmd(c, f"systemctl start {SERVICE_NAME}")
    c.close()

    print("  启动中 (15s)...")
    time.sleep(15)
    c2 = connect()
    r, _ = cmd(c2, f"systemctl status {SERVICE_NAME} --no-pager")
    print(r)
    c2.close()

    print("\n========================================")
    print(f" 部署完成! http://{SERVER}:8080/")
    print(" admin / Init@123456")
    print("========================================\n")

if __name__ == "__main__":
    main()