#!/usr/bin/env python3
import paramiko, time

SERVER = "156.233.229.174"
PORT = 22
USER = "root"
PASS = "2Je6mq843Y5y"

c = paramiko.SSHClient()
c.set_missing_host_key_policy(paramiko.AutoAddPolicy())
c.connect(SERVER, port=PORT, username=USER, password=PASS, timeout=30)
transport = c.get_transport()
transport.set_keepalive(30)

def cmd(text):
    stdin, stdout, stderr = c.exec_command(text, timeout=120)
    stdin.channel.recv_exit_status()
    return stdout.read().decode(errors='replace')

print("[1] 检查BT面板...")
r = cmd("ls /www/server/panel/BT-Panel 2>/dev/null && echo FOUND || echo NOT_FOUND").strip()
print(f"  {r}")

if "FOUND" in r:
    print("[2] BT面板已安装，获取信息...")
    print(cmd("bt 14"))
    print(cmd("bt 5"))
else:
    print("[2] BT面板未安装，开始安装...")
    print("  下载中...")
    cmd("curl -sSO https://download.bt.cn/install/install_panel.sh")
    print("  运行安装脚本...")
    stdin, stdout, stderr = c.exec_command("bash install_panel.sh ed8484bec", timeout=600)
    for line in iter(lambda: stdout.readline(), ""):
        if line:
            print(f"  {line}", end="")
        if "外网面板地址" in line or "初始密码" in line or "failed" in line.lower():
            break
    print("\n  等待30秒...")
    time.sleep(30)
    print("  获取面板信息...")
    print(cmd("bt 14"))
    print(cmd("bt 5"))

c.close()
print("完成")
