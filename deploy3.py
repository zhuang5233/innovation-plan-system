#!/usr/bin/env python3
"""大创 - 公共托管部署 v2"""
import os, sys, time, json, urllib.request, urllib.error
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
    transport = c.get_transport()
    transport.set_keepalive(5)
    _, o, e = c.exec_command(cmd, timeout=120)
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

def try_upload(url, field_name, file_path, extra_headers=None):
    print(f"  尝试 {url}...")
    try:
        with open(file_path, 'rb') as f:
            req = urllib.request.Request(url, data=f, method='POST')
            req.add_header('Content-Type', 'application/octet-stream')
            if extra_headers:
                for k, v in extra_headers.items():
                    req.add_header(k, v)
            with urllib.request.urlopen(req, timeout=300) as resp:
                body = resp.read().decode()
                return body
    except Exception as e:
        return f"ERROR: {e}"

def main():
    print("\n========================================")
    print(" 大创训练计划管理系统 - 文件托管部署")
    print("========================================\n")

    jar_path = Path(JAR_FILE)
    if not jar_path.exists():
        print("[ERROR] JAR not found.")
        sys.exit(1)
    size_mb = jar_path.stat().st_size / (1024*1024)
    print(f"[INFO] JAR: {size_mb:.1f} MB\n")

    download_url = None

    # 1. tmpfiles.org API v2
    print("[1/5] 上传到 tmpfiles.org...")
    url = "https://tmpfiles.org/api/v2/upload"
    try:
        import urllib3
        with open(jar_path, 'rb') as f:
            http = urllib3.PoolManager(timeout=urllib3.Timeout(connect=10, read=300))
            r = http.request(
                'POST', url,
                fields={'file': ('app.jar', f.read(), 'application/octet-stream')}
            )
        print(f"  Status: {r.status}")
        if r.status == 200:
            data = json.loads(r.data)
            if 'data' in data and 'url' in data['data']:
                download_url = data['data']['url']
                print(f"  OK: {download_url}")
    except Exception as e:
        print(f"  tmpfiles.org error: {e}")

    if not download_url:
        print("\n[2/5] 尝试 catbox.moe (匿名上传)...")
        try:
            import urllib3
            with open(jar_path, 'rb') as f:
                http = urllib3.PoolManager(timeout=urllib3.Timeout(connect=10, read=300))
                r = http.request(
                    'POST', 'https://catbox.moe/user/api.php',
                    fields={'reqtype': 'fileupload'},
                    upload_files=[('fileToUpload', 'app.jar', f.read(), 'application/java-archive')]
                )
            print(f"  Status: {r.status}")
            if r.status == 200:
                body = r.data.decode()
                if body.startswith('https://'):
                    download_url = body.strip()
                    print(f"  OK: {download_url}")
        except Exception as e:
            print(f"  catbox error: {e}")

    if not download_url:
        print("\n[3/5] 尝试 litterbox.catbox.moe (临时托管)...")
        try:
            import urllib3
            with open(jar_path, 'rb') as f:
                http = urllib3.PoolManager(timeout=urllib3.Timeout(connect=10, read=300))
                r = http.request(
                    'POST', 'https://litterbox.catbox.moe/resources/internals/api.php',
                    fields={'reqtype': 'fileupload', 'time': '72h'},
                    upload_files=[('fileToUpload', 'app.jar', f.read(), 'application/java-archive')]
                )
            print(f"  Status: {r.status}")
            if r.status == 200:
                body = r.data.decode()
                if body.startswith('https://'):
                    download_url = body.strip()
                    print(f"  OK: {download_url}")
        except Exception as e:
            print(f"  litterbox error: {e}")

    if not download_url:
        print("\n[ERROR] 所有托管服务均失败。")
        print("请手动上传JAR到服务器。")
        sys.exit(1)

    print(f"\n[4/5] 服务器下载JAR: {download_url}")
    cmd = (f"curl -L -o {REMOTE_DIR}/app.jar '{download_url}' "
            f"--connect-timeout 60 --max-time 600 && "
            f"ls -lh {REMOTE_DIR}/app.jar && echo OK || echo FAIL")
    result = ssh_cmd(cmd)
    print(f"  {result.strip()[:300]}")
    if "OK" not in result:
        print("[ERROR] 下载失败")
        sys.exit(1)

    print("[5/5] 配置systemd...")
    sftp_write(UNIT, f"/etc/systemd/system/{SERVICE_NAME}.service")
    ssh_cmd("systemctl daemon-reload")
    ssh_cmd(f"systemctl enable {SERVICE_NAME}")
    ssh_cmd(f"systemctl stop {SERVICE_NAME} 2>/dev/null")
    ssh_cmd(f"systemctl start {SERVICE_NAME}")
    time.sleep(15)
    status = ssh_cmd(f"systemctl status {SERVICE_NAME} --no-pager")
    print(status)

    print("\n========================================")
    print(f" 部署完成! http://{SERVER}:8080/")
    print(" admin / Init@123456")
    print("========================================\n")

if __name__ == "__main__":
    main()