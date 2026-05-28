#!/usr/bin/env python3
import paramiko

SERVER = "156.233.229.174"
PORT = 22
USER = "root"
PASS = "2Je6mq843Y5y"

c = paramiko.SSHClient()
c.set_missing_host_key_policy(paramiko.AutoAddPolicy())
c.connect(SERVER, port=PORT, username=USER, password=PASS, timeout=20)
t = c.get_transport()
t.set_keepalive(30)

# Zeabur 安装命令（使用 root 用户执行）
install_cmd = "curl -fsSL https://api.zeabur.com/mesh-server/install.sh | bash"

print("执行 Zeabur 安装...")
stdin, stdout, stderr = c.exec_command(install_cmd, timeout=180)
stdin.channel.recv_exit_status()

out = stdout.read().decode(errors="replace")
err = stderr.read().decode(errors="replace")
print(out)
if err:
    print("错误:", err[:300])

c.close()
