# 轻悬文 · FloatLite

在 Android 上把文字和图片悬浮在其他应用上方，方便对照截图、查看清单。支持 Android 8.0 及以上版本。

[下载最新版 APK](https://github.com/githubxander1/FloatLite/releases/latest/download/FloatLite.apk)

## 快速上手

例如，想对照截图填写表单，可以先把截图悬浮在屏幕一角，再切到表单应用。挡住输入框时，轻点图片收成圆点，再点一次恢复。

1. 打开轻悬文，允许在其他应用上层显示。
2. 点「＋文案」输入文字，或点「＋图片」选择本机图片。
3. 点「加入悬浮 / 更新当前条目」，或在「管理悬浮」勾选多条后点「应用」。
4. 单指拖动，轻点收起或展开。图片支持双指缩放，长文可上下滚动。

文字支持 5–60 sp 和左右对齐。图片会在应用内保存压缩副本。所有窗口共用一个前台服务，系统省电策略可能影响后台运行。应用未申请网络权限。

## 管理多个悬浮窗

- **同时显示**　点「管理悬浮」，勾选多条文案或图片，再点「应用」。
- **单独关闭**　取消勾选对应条目后点「应用」。条目仍会保存在列表里。
- **编辑文字**　点顶部「切换条目」，选择要修改的文案，调整字号或左右对齐，再点「加入悬浮 / 更新当前条目」。
- **全部关闭**　点「全部关闭」即可停止悬浮服务。

## 自行构建

Windows PowerShell 7，JDK 17，Android SDK Platform 34 和 Build Tools 34.0.0。设置 JAVA_HOME 和 ANDROID_HOME 后运行：

    pwsh -File ./build.ps1

输出 FloatLite.apk。脚本使用本机 Android 调试签名。自行构建时，签名必须一致才能覆盖安装。卸载将清除本机条目。

## 许可证

项目代码采用 [Apache License 2.0](LICENSE)。

启动图标改编自 [Lucide Layers 2](https://lucide.dev/icons/layers-2)，许可见 [ICON-LICENSE.txt](ICON-LICENSE.txt)。

