#!/usr/bin/env python3
import paramiko, time

SERVER, PORT, USER, PASS = "156.233.229.174", 22, "root", "2Je6mq843Y5y"
BT_PASSWORD = "ed8484bec"

print("连接服务器...")
c = paramiko.SSHClient()
c.set_missing_host_key_policy(paramiko.AutoAddPolicy())
c.connect(SERVER, port=PORT, username=USER, password=PASS, timeout=30)
t = c.get_transport()
t.set_keepalive(30)

def cmd(text, timeout=30):
    stdin, stdout, stderr = c.exec_command(text, timeout=timeout)
    stdin.channel.recv_exit_status()
    return stdout.read().decode(errors='replace') + stderr.read().decode(errors='replace')

print("检查BT面板:", cmd("ls /www/server/panel/BT-Panel 2>/dev/null && echo FOUND || echo NOT_FOUND").strip())

# 直接用完整单行命令启动BT安装
install_cmd = "curl -sSO https://download.bt.cn/install/install_panel.sh && nohup bash install_panel.sh {BT_PASSWORD} > /tmp/bt.log 2>&1 &"
print("执行:", install_cmd[:80])
r = cmd(install_cmd, timeout=15)
print("返回:", r[:200] if r else "(无输出,后台运行)")

print("安装已后台启动，等待3分钟...")
time.sleep(180)

# 检查安装结果
r_check = cmd("cat /tmp/bt.log 2>/dev/null | tail -20")
print("日志尾部:", r_check[:500])

r_found = cmd("ls /www/server/panel/BT-Panel 2>/dev/null && echo FOUND || echo NOT_FOUND").strip()
print("安装后状态:", r_found)

if "FOUND" in r_found:
    r_addr = cmd("bt 14")
    r_user = cmd("bt 5")
    print("面板地址:", r_addr[:300])
    print("初始密码:", r_user[:200])
else:
    print("仍未安装，可能需要更长时间或手动安装。")
    print("日志:", cmd("cat /tmp/bt.log 2>/dev/null | tail -30"))

c.close()
