# 不安装 Android Studio，使用 GitHub 云端打包 APK

这个版本已经内置 GitHub Actions 自动打包脚本。

## 操作步骤

1. 登录 GitHub。
2. 新建一个仓库，建议选择 Public。
3. 把本工程里的所有文件上传到仓库根目录。
   - 注意：不是上传压缩包本身，而是上传解压后的所有文件。
   - 根目录应该能看到 `app`、`.github`、`build.gradle.kts`、`settings.gradle.kts`。
4. 上传完成后，打开仓库顶部的 `Actions`。
5. 如果页面提示启用 Actions，点击允许。
6. 选择 `Build Debug APK`。
7. 点击 `Run workflow`。
8. 等待构建完成后，进入构建记录。
9. 在页面底部找到 `Artifacts`。
10. 下载 `AutoClickerApp-debug-apk`。
11. 解压后可以得到 `app-debug.apk`。
12. 把 APK 传到手机，点击安装。

## 手机安装注意事项

第一次安装时，手机可能会提示“禁止安装未知来源应用”。需要在系统设置中允许当前文件管理器或浏览器安装未知来源应用。

安装完成后，还需要：

1. 打开 App；
2. 授权悬浮窗权限；
3. 打开无障碍设置；
4. 启用“定时连点器服务”；
5. 进入目标应用使用悬浮按钮。
