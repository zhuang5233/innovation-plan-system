#!/usr/bin/env python3
"""
大创训练计划管理系统 - 服务器部署脚本 v4
修复: 添加KeepAlive防止连接断开
"""
import os
import sys
import time
import base64
import paramiko
from pathlib import Path

SERVER = "156.233.229.174"
PORT = 22
USER = "root"
PASS = "2Je6mq843Y5y"
REMOTE_DIR = "/opt/innovation-plan-system"
JAR_FILE = "target/innovation-plan-system-0.0.1-SNAPSHOT.jar"
SERVICE_NAME = "innovation"
CHUNK_SIZE = 32 * 1024

SERVICE_UNIT = f"""[Unit]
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
    client = paramiko.SSHClient()
    client.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    client.connect(SERVER, port=PORT, username=USER, password=PASS,
                    timeout=30, banner_timeout=30, auth_timeout=30)
    transport = client.get_transport()
    transport.set_keepalive(5)
    return client

def run_cmd(client, cmd):
    stdin, stdout, stderr = client.exec_command(cmd, timeout=60)
    stdin.channel.recv_exit_status()
    out = stdout.read().decode('utf-8', errors='replace')
    err = stderr.read().decode('utf-8', errors='replace')
    return out, err

def send_chunk(client, remote_file, chunk):
    cmd = f"echo '{chunk}' >> {remote_file}"
    out, err = run_cmd(client, cmd)
    return "OK" not in out or err

def main():
    print("\n========================================")
    print(" 大创训练计划管理系统 - 服务器部署 v4")
    print("========================================\n")

    jar_path = Path(JAR_FILE)
    if not jar_path.exists():
        print("[ERROR] JAR not found.")
        sys.exit(1)

    size_mb = jar_path.stat().st_size / (1024 * 1024)
    print(f"[INFO] JAR: {size_mb:.1f} MB")

    print(f"[Step 1] Connecting to {SERVER}...")
    try:
        client = connect()
        print("  Connected OK")
    except Exception as e:
        print(f"[ERROR] {e}")
        sys.exit(1)

    print("[Step 2] Encoding JAR...")
    encoded = base64.b64encode(jar_path.read_bytes()).decode('ascii')
    total_chunks = (len(encoded) + CHUNK_SIZE - 1) // CHUNK_SIZE
    print(f"  {len(encoded):,} chars, {total_chunks} chunks @ {CHUNK_SIZE:,} bytes")

    print("[Step 3] Transferring base64 chunks...")
    run_cmd(client, f"mkdir -p {REMOTE_DIR} && rm -f {REMOTE_DIR}/app.jar.b64")

    last_pct = -1
    for i in range(0, len(encoded), CHUNK_SIZE):
        chunk = encoded[i:i + CHUNK_SIZE]
        chunk_num = i // CHUNK_SIZE + 1
        pct = (i * 100) // len(encoded)
        if pct != last_pct and pct % 5 == 0:
            print(f"  {pct}% ({chunk_num}/{total_chunks})")
            last_pct = pct
        cmd = f"echo '{chunk}' >> {REMOTE_DIR}/app.jar.b64"
        try:
            run_cmd(client, cmd)
        except Exception as e:
            print(f"  Reconnecting at {pct}%...")
            try:
                client = connect()
            except Exception as e2:
                print(f"  Reconnect failed: {e2}")
                sys.exit(1)
            run_cmd(client, f"echo '{chunk}' >> {REMOTE_DIR}/app.jar.b64")
    print("  100% Done")

    print("[Step 4] Decoding...")
    out, err = run_cmd(client,
        f"cd {REMOTE_DIR} && base64 -d app.jar.b64 > app.jar && rm -f app.jar.b64 "
        f"&& ls -lh app.jar && echo OK || echo FAIL")
    if "OK" not in out:
        print(f"  {out.strip()}")
        if err: print(f"  {err.strip()[:200]}")
        client.close()
        sys.exit(1)
    print(f"  {out.strip()}")

    print("[Step 5] Configuring service...")
    sftp = client.open_sftp()
    with sftp.file(f"/etc/systemd/system/{SERVICE_NAME}.service", 'w') as f:
        f.write(SERVICE_UNIT)
    sftp.close()

    run_cmd(client, "systemctl daemon-reload")
    run_cmd(client, f"systemctl enable {SERVICE_NAME}")
    run_cmd(client, f"systemctl stop {SERVICE_NAME} 2>/dev/null; systemctl start {SERVICE_NAME}")

    print("  Starting... (waiting 15s)")
    time.sleep(15)
    _, status_out, _ = run_cmd(client, f"systemctl status {SERVICE_NAME} --no-pager")
    print(f"\n{status_out}")

    print("\n========================================")
    print(f" Deploy OK! http://{SERVER}:8080/")
    print(" admin / Init@123456")
    print("========================================\n")

    client.close()

if __name__ == "__main__":
    main()