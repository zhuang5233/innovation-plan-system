#!/usr/bin/env python3
"""安装 BT 面板并部署大创系统"""
import paramiko, time

SERVER, PORT, USER, PASS = "156.233.229.174", 22, "root", "2Je6mq843Y5y"
BT_PASSWORD = "ed8484bec"

print("连接服务器...")
c = paramiko.SSHClient()
c.set_missing_host_key_policy(paramiko.AutoAddPolicy())
c.connect(SERVER, port=PORT, username=USER, password=PASS, timeout=30)
t = c.get_transport()
t.set_keepalive(30)

def cmd(text, timeout=120):
    stdin, stdout, stderr = c.exec_command(text, timeout=timeout)
    stdin.channel.recv_exit_status()
    return stdout.read().decode(errors='replace')

print("系统信息:", cmd("cat /etc/os-release | grep PRETTY").strip())

# 检查BT面板
r = cmd("ls /www/server/panel/BT-Panel 2>/dev/null && echo FOUND || echo NOT_FOUND").strip()
print(f"BT面板状态: {r}")

if "FOUND" not in r:
    print("安装BT面板中（可能需要3-10分钟）...")
    print("下载脚本...")
    cmd("curl -sSO https://download.bt.cn/install/install_panel.sh")
    print("执行安装（后台运行）...")
    cmd("nohup bash install_panel.sh " + BT_PASSWORD + " > /tmp/bt_install.log 2>&1 &")
    print("等待安装完成（3分钟）...")
    time.sleep(180)
    r = cmd("ls /www/server/panel/BT-Panel 2>/dev/null && echo FOUND || echo NOT_FOUND").strip()
    print(f"安装后状态: {r}")

print("\n获取BT面板信息...")
panel_addr = cmd("bt 14")
panel_user = cmd("bt 5")
print("面板地址:", panel_addr[:300])
print("初始用户名:", panel_user[:100])

print("\n获取SSH端口（如已改）...")
print("SSH端口:", cmd("cat /www/server/panel/config.py 2>/dev/null | grep port | head -3"))

print("\n如果SSH端口已改，请在SSH客户端中更新端口。")
print("完成后请访问BT面板地址，用上面获取的用户名密码登录。")
c.close()
