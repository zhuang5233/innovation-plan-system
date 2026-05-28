#!/usr/bin/env python3
"""
大创训练计划管理系统 - 公共文件托管部署策略
JAR -> transfer.sh / file.io / tmpfiles.org -> 服务器curl下载 -> 启动
"""
import os, sys, time, requests
from pathlib import Path

JAR_FILE = "target/innovation-plan-system-0.0.1-SNAPSHOT.jar"
SERVER = "156.233.229.174"
PORT = 22
USER = "root"
PASS = "2Je6mq843Y5y"
REMOTE_DIR = "/opt/innovation-plan-system"
SERVICE_NAME = "innovation"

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

def ssh_cmd(cmd):
    import paramiko
    c = paramiko.SSHClient()
    c.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    c.connect(SERVER, port=PORT, username=USER, password=PASS, timeout=30)
    _, o, e = c.exec_command(cmd)
    o.channel.recv_exit_status()
    r = o.read().decode(errors='replace')
    c.close()
    return r

def sftp_write(content, remote_path):
    import paramiko
    c = paramiko.SSHClient()
    c.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    c.connect(SERVER, port=PORT, username=USER, password=PASS, timeout=30)
    sf = c.open_sftp()
    with sf.file(remote_path, 'w') as f:
        f.write(content)
    sf.close()
    c.close()

def main():
    print("\n========================================")
    print(" 大创训练计划管理系统 - 公共托管部署")
    print("========================================\n")

    jar_path = Path(JAR_FILE)
    if not jar_path.exists():
        print("[ERROR] JAR not found.")
        sys.exit(1)
    print(f"[INFO] JAR: {jar_path.stat().st_size / (1024*1024):.1f} MB")

    print("[1/6] 上传到 transfer.sh...")
    try:
        with open(jar_path, 'rb') as f:
            r = requests.post(
                'https://transfer.sh/innovation-plan-system.jar',
                files={'file': f},
                timeout=(30, 300)
            )
        if r.status_code == 200:
            download_url = r.text.strip()
            print(f"  OK: {download_url}")
        else:
            print(f"  transfer.sh failed: {r.status_code} {r.text[:200]}")
            download_url = None
    except Exception as e:
        print(f"  transfer.sh error: {e}")
        download_url = None

    if not download_url:
        print("\n[1b/6] 尝试 tmpfiles.org...")
        try:
            import urllib3
            with open(jar_path, 'rb') as f:
                http = urllib3.PoolManager(timeout=urllib3.Timeout(connect=10, read=300))
                r = http.request(
                    'POST',
                    'https://tmpfiles.org/api/v1/upload',
                    fields={'file': ('app.jar', f, 'application/java-archive')}
                )
            if r.status == 200:
                import json
                data = json.loads(r.data)
                download_url = data['data']['url'].replace('\\/', '/')
                print(f"  OK: {download_url}")
            else:
                print(f"  tmpfiles.org failed: {r.status}")
                download_url = None
        except Exception as e:
            print(f"  tmpfiles.org error: {e}")
            download_url = None

    if not download_url:
        print("[ERROR] 所有公共托管服务均失败。")
        print("请手动上传JAR到服务器:")
        print("  1. 用MobaXterm/Xshell等SFTP客户端直接拖拽上传")
        print("  2. 或用控制台文件管理器")
        sys.exit(1)

    print("[2/6] 服务器下载JAR...")
    cmd = (f"curl -L -o {REMOTE_DIR}/app.jar '{download_url}' "
            f"--connect-timeout 30 --max-time 600 && "
            f"ls -lh {REMOTE_DIR}/app.jar && echo OK || echo FAIL")
    result = ssh_cmd(cmd)
    print(f"  {result.strip()}")

    if "OK" not in result:
        print("[ERROR] 下载失败")
        sys.exit(1)

    print("[3/6] 配置systemd服务...")
    sftp_write(UNIT, f"/etc/systemd/system/{SERVICE_NAME}.service")

    print("[4/6] 重载systemd...")
    ssh_cmd("systemctl daemon-reload")
    ssh_cmd(f"systemctl enable {SERVICE_NAME}")
    ssh_cmd(f"systemctl stop {SERVICE_NAME} 2>/dev/null")

    print("[5/6] 启动服务...")
    ssh_cmd(f"systemctl start {SERVICE_NAME}")

    print("[6/6] 等待启动 (15s)...")
    time.sleep(15)
    status = ssh_cmd(f"systemctl status {SERVICE_NAME} --no-pager")
    print(status)

    print("\n========================================")
    print(f" 部署完成! http://{SERVER}:8080/")
    print(" admin / Init@123456")
    print("========================================\n")

if __name__ == "__main__":
    main()