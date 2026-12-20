# 知糖桌面悬浮窗

Windows 桌面血糖悬浮窗，从 Nightscout 读取动态血糖和曲线。

## 功能

- 始终置顶的无边框悬浮窗，可拖动、收起、调节大小和透明度
- 显示当前血糖、趋势箭头、变化值和曲线
- 系统托盘常驻，支持后台刷新
- 全屏/打游戏时自动进入「虚无查看」：窗口变淡且鼠标穿透，减少误触
- 本机配置使用 Windows DPAPI 加密保存

## 独立 exe

打好的 `知糖悬浮窗.exe` 可以单独拷到新电脑双击运行，不必安装 Python 或 PySide6。

重新打包：

```powershell
powershell -ExecutionPolicy Bypass -File desktop-float\build_exe.ps1
```

产物在 `desktop-float\dist\知糖悬浮窗.exe`。

## 源码运行

1. 安装 [Python 3.10+](https://www.python.org/downloads/)
2. 双击 `启动.bat`
3. 在设置里填写 Nightscout 地址，以及 API Secret 或只读 Token

演示模式（不连站点）：

```bat
启动.bat --demo
```

也可以手动安装依赖后运行：

```bat
py -3 -m venv .venv
.venv\Scripts\python.exe -m pip install -r requirements.txt
.venv\Scripts\python.exe -m nightscout_float
```

## 说明

本窗口只展示 Nightscout 上已有的血糖数据，不能替代血糖仪、CGM 接收器或医生建议。
配置保存在 `%APPDATA%\NightscoutFloat`，换电脑后需要重新填写站点。
