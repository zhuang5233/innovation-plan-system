#!/usr/bin/env python3
"""
大创训练计划管理系统 - GitHub Releases 部署策略
1. 启动本地HTTP上传GitHub (需要手动: 创建tag -> push -> github上传release)
2. 如果GitHub不可达，改用 gitee 或直接curl上传
"""
import os, sys, time, base64, http.server, urllib.request

SERVER = "156.233.229.174"
PORT = 22
USER = "root"
PASS = "2Je6mq843Y5y"
REMOTE_DIR = "/opt/innovation-plan-system"
JAR_FILE = "target/innovation-plan-system-0.0.1-SNAPSHOT.jar"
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

def ssh_cmd(cmd, host=f"{USER}@{SERVER}", port=PORT, pw=PASS):
    import paramiko
    c = paramiko.SSHClient()
    c.set_missing_host_key_policy(paramiko.AutoAddPolicy())
    c.connect(host, port=port, username=USER, password=pw, timeout=30)
    _, o, e = c.exec_command(cmd)
    r = o.read().decode(errors='replace')
    c.close()
    return r

def main():
    print("\n==== GitHub Release 部署方案 ====\n")
    print("步骤说明:")
    print("1. 在GitHub上创建一个新Repository")
    print("2. 进入项目目录, 执行:")
    print("   git init && git add . && git commit -m 'init'")
    print("   git remote add origin https://github.com/YOUR_NAME/innovation-plan-system.git")
    print("   git tag v1.0 && git push origin v1.0")
    print("   (GitHub会自动创建Release)")
    print("3. 告诉我你的GitHub Release下载链接, 我帮你配置并启动\n")
    print("或者如果你有Gitee账号,我可以直接用Gitee...\n")
    print("或者, 最简单方式:")
    print("直接告诉我你服务器的VNC/控制台密码,我用控制台上传文件\n")
    print("当前最可靠方案: 请手动下载JAR到本地,然后告诉我,我用scp分块上传\n")

    # Try to find a publicly reachable URL for the JAR
    # Check if server can reach common CDNs
    print("尝试检查服务器网络状态...")
    try:
        r = ssh_cmd("curl -s -o /dev/null -w '%{http_code}' https://github.com --connect-timeout 5")
        print(f"  GitHub reachable: {r.strip()}")
    except:
        print("  网络检查失败")

    r2 = ssh_cmd("curl -s -o /dev/null -w '%{http_code}' https://gitee.com --connect-timeout 5")
    print(f"  Gitee reachable: {r2.strip()}")

    # Also check if server can reach pypi or other mirrors
    r3 = ssh_cmd("curl -s -o /dev/null -w '%{http_code}' https://mirrors.aliyun.com --connect-timeout 5")
    print(f"  Aliyun mirror reachable: {r3.strip()}")

if __name__ == "__main__":
    main()