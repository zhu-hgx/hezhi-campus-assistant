# 发布与签名说明

本文档记录合职助手的发布流程、签名配置与测试包约定。

## 1. 版本号

- 修改 `app/build.gradle.kts` 的 `versionCode` 与 `versionName`。
- 同步修改 `app/src/main/java/com/hezhi/assistant/SampleData.kt` 中的 `VERSION`。
- 同步更新 `README.md`、`docs/index.html`、`docs/update.json` 的版本、下载链接、SHA-256 与文件大小。
- 测试包使用 `-test` 后缀（例如 `1.0.0-test`），**不提交、不推送、不更新官网和 update.json**，只放到手机下载目录给用户试用。

## 2. 签名

### 测试包
未配置签名时，Release 构建自动使用本机调试签名，便于覆盖安装旧测试版本。

### 正式发布签名
不要把签名文件或密码提交到仓库。二选一：

**方式 A：环境变量**

```bash
export HEZHI_KEYSTORE_PATH=/绝对路径/hezhi-release.jks
export HEZHI_KEYSTORE_PASSWORD='...'
export HEZHI_KEY_ALIAS='...'
export HEZHI_KEY_PASSWORD='...'
```

**方式 B：项目根目录 `keystore.properties`（已在 .gitignore 中）**

```properties
storeFile=/绝对路径/hezhi-release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

配置后执行：

```bash
/opt/gradle-8.11.1/bin/gradle testDebugUnitTest assembleRelease
```

注意：更换签名后，旧版本用户无法直接覆盖安装，需要先卸载旧版（会清除本地数据）。正式签名密钥请离线备份，丢失后无法发布可覆盖升级的新版本。

## 3. 发布前检查

1. `testDebugUnitTest` 全部通过。
2. `assembleRelease` 成功，APK 的 `versionCode` / `versionName` 正确。
3. 检查 `apksigner verify --verbose` 的 v2 签名结果。
4. 计算 APK SHA-256 与大小，写入 `docs/update.json`。
5. 用测试包确认通知、小组件、付款码和更新检查正常。
6. 更新 README 更新日志与官网 `changelog`。
7. 提交并推送 `main` 与 tag，创建 GitHub Release，上传 APK、源码包和 `SHA256SUMS.txt`。
8. 等 GitHub Pages 部署后，检查线上 `update.json` 与官网首页版本号。

## 4. 已知边界

- 小组件为系统桌面提供，不同品牌桌面可能限制刷新频率。
- 本地通知与定时检查受系统省电、自启动、强行停止影响，不保证秒级或绝对准时。
- 当前正式发布前仍需在真实设备上验证新签名安装、覆盖升级和核心流程。
