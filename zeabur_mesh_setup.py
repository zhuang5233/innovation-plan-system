#!/usr/bin/env python3
"""Zeabur Mesh - 绑定并部署"""
import paramiko, time

SERVER, PORT, USER, PASS = "156.233.229.174", 22, "root", "2Je6mq843Y5y"
REMOTE = "/opt/innovation-plan-system"
JAR = "target/innovation-plan-system-0.0.1-SNAPSHOT.jar"

c = paramiko.SSHClient()
c.set_missing_host_key_policy(paramiko.AutoAddPolicy())
c.connect(SERVER, port=PORT, username=USER, password=PASS, timeout=20)
t = c.get_transport()
t.set_keepalive(30)

def cmd(text, timeout=60):
    stdin, stdout, stderr = c.exec_command(text, timeout=timeout)
    stdin.channel.recv_exit_status()
    return stdout.read().decode(errors="replace")

print("=== 服务器检查 ===")
print(cmd("cat /etc/os-release | grep PRETTY").strip())

# 检查 Java
java_ver = cmd("java -version 2>&1 | head -1")
print("Java:", java_ver.strip())

if "java version" not in java_ver and "openjdk" not in java_ver:
    print("安装 OpenJDK 17...")
    cmd("apt-get install -y openjdk-17-jre-headless 2>&1 | tail -3")
    print("Java安装完成:", cmd("java -version 2>&1 | head -1").strip())

# 创建目录
cmd(f"mkdir -p {REMOTE}")

# 检查现有JAR
existing = cmd(f"ls -lh {REMOTE}/app.jar 2>/dev/null | tail -1").strip()
print("现有JAR:", existing if existing else "无")

print("\n=== 等待手动上传 JAR ===")
print(f"请通过 Zeabur 的文件管理器上传 JAR 到 /opt/innovation-plan-system/")
print(f"或在其他终端执行: scp innovation-plan-system-0.0.1-SNAPSHOT.jar root@156.233.229.174:{REMOTE}/app.jar")

c.close()
print("完成！服务器已准备好，等待上传 JAR")
