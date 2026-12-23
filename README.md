# 轻悬文 · FloatLite

在 Android 上把文字和图片悬浮在其他应用上方，方便对照截图、查看清单。支持 Android 8.0 及以上版本。

[下载最新版 APK](https://github.com/githubxander1/FloatLite/releases/latest/download/FloatLite.apk)

## 使用

1. 打开轻悬文，允许在其他应用上层显示。
2. 点「＋文案」输入文字，或点「＋图片」选择本机图片。
3. 点「加入悬浮 / 更新当前条目」，或在「管理悬浮」勾选多条后点「应用」。
4. 单指拖动，轻点收起或展开。图片支持双指缩放，长文可上下滚动。

文字支持 5–60 sp 和左右对齐。图片会在应用内保存压缩副本。所有窗口共用一个前台服务，系统省电策略可能影响后台运行。应用未申请网络权限。

## 构建

Windows PowerShell 7，JDK 17，Android SDK Platform 34 和 Build Tools 34.0.0。设置 JAVA_HOME 和 ANDROID_HOME 后运行：

    pwsh -File ./build.ps1

输出 FloatLite.apk。脚本使用本机 Android 调试签名。自行构建时，签名必须一致才能覆盖安装。卸载将清除本机条目。

## 图标

启动图标改编自 [Lucide Layers 2](https://lucide.dev/icons/layers-2)，许可见 [ICON-LICENSE.txt](ICON-LICENSE.txt)。
