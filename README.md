<div align="center">

**TODO：项目 Logo 待补充**

# 合肥职业技术学院助手（合职助手）

**把合职的每一天，装进这一个 App**

面向合肥职业技术学院的非官方 Android 校园助手。当前版本 `0.12.0`，包名 `com.hezhi.assistant`；原生 Kotlin + Jetpack Compose，四个底部 Tab（课程表 / 学习 / 取件 / 生活）；本地优先、不设自建后端，采用 MIT 协议。快递平台中心承自 [nigong-HAUTers](https://github.com/zzhouse666/nigong-HAUTers)（MIT），项目与学校及各平台均无隶属关系。

[![最新版本](https://img.shields.io/github/v/release/zhu-hgx/hezhi-campus-assistant?label=%E6%9C%80%E6%96%B0%E7%89%88%E6%9C%AC&color=174B8E)](https://github.com/zhu-hgx/hezhi-campus-assistant/releases/latest)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&logoColor=white)](https://github.com/zhu-hgx/hezhi-campus-assistant/releases/latest)
![Kotlin 2.0.21](https://img.shields.io/badge/Kotlin-2.0.21-475569?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-2024.12.01-1D4ED8)
[![License MIT](https://img.shields.io/badge/License-MIT-6B7280)](LICENSE)

[快速下载](#quick-download) · [功能模块](#features) · [源码构建](#build) · [隐私与安全](#privacy) · [更新日志](#changelog)

</div>

---

<a id="quick-download"></a>

## 📦 快速下载（多线路加速）

**系统要求**：Android 8.0（API 26）及以上；当前 APK 为多架构通用包（`arm64-v8a`、`armeabi-v7a`、`x86`、`x86_64`）；安装包大小约 59.5 MB。覆盖安装同签名版本可保留课表、登录状态和本地设置。

| 渠道 | 适用网络 | 下载链接 |
| --- | --- | --- |
| **GitHub Releases（官方直连）** | 可访问 GitHub 的网络 | [最新版本 v0.12.0](https://github.com/zhu-hgx/hezhi-campus-assistant/releases/latest) · [全部历史版本](https://github.com/zhu-hgx/hezhi-campus-assistant/releases) |
| **CDN 主线（gh-proxy.com）** | 国内优先线路 | [下载 v0.12.0 APK](https://gh-proxy.com/https://github.com/zhu-hgx/hezhi-campus-assistant/releases/download/v0.12.0/hezhi-assistant-0.12.0.apk) |
| **亚太加速（gh-proxy.org）** | 海外 / 亚太加速线路 | [下载 v0.12.0 APK](https://gh-proxy.org/https://github.com/zhu-hgx/hezhi-campus-assistant/releases/download/v0.12.0/hezhi-assistant-0.12.0.apk) |
| **多线备用代理（ghproxy.vip）** | 多线路备用 | [下载 v0.12.0 APK](https://ghproxy.vip/https://github.com/zhu-hgx/hezhi-campus-assistant/releases/download/v0.12.0/hezhi-assistant-0.12.0.apk) |
| **国内备用节点（gh.h233.eu.org）** | 国内备用节点 | [下载 v0.12.0 APK](https://gh.h233.eu.org/https://github.com/zhu-hgx/hezhi-campus-assistant/releases/download/v0.12.0/hezhi-assistant-0.12.0.apk) |

> 加速线路为第三方公共 GitHub 代理，线路可能随网络环境变化而失效，无法访问时请切换其他线路或使用官方直连。在微信 / QQ 内打开时，请改用系统浏览器下载。当前 Release 使用本机调试密钥签名，便于个人安装和覆盖升级；公开发布前请换成正式签名。主仓库 `dist/` 仅保留最新版，历史 APK 与源码包存放在 Releases。

在手机「文件管理」中打开 APK 并按系统提示允许安装未知来源应用；已安装旧版本可直接覆盖升级。首次使用可在「关于」运行自检或一键诊断：自检不读取真实数据，一键诊断只做只读网络探测，不修改账号状态。

---

<a id="features"></a>

## 🗂️ 功能模块

### 📅 课程表

- **教务同步**：支持「学号密码获取课表」直连和「网页登录获取课表」备用两种方式，只读读取「专业管理系统」当前学期课表。
  - **学号密码直连（默认）**：在首次设置第二页或课程表右上角「+ → 学号密码获取课表」输入学号和学校统一身份认证密码；应用经 WebVPN/CAS 提交登录，访问「专业管理系统」学生课表并解析当前学期（第一/第二学期）的 HTML 课表。登录成功后学号、密码和会话 Cookie 使用 Android Keystore 加密保存，会话失效时可用已保存的密码自动重登；可在直连弹窗中清除教务登录会话和保存的密码。
  - **网页登录（备用）**：点击「+ → 网页登录获取课表」后，在 App 内打开学校官方页面；登录后选择学年学期/周次并点「查询」，等课表显示后点右上角「读取本页」。App 读取当前页（含同源 iframe）的课表表格。这条流程的学号、密码和验证码只在官方页面输入，会话 Cookie 由系统 WebView 保存。
  - **每次成功读取都会新建一张独立课表**，不会合并、替换或清空已有课表。已有当前课表时不会自动切换，只有原本没有当前课表时才会把新表设为当前。每张表记录来源和获取时间，可在课表管理中手动切换或删除重复导入。`AcademicParsers` 中的新版正方 `/jwglxt` 适配代码保留，但不用于本校当前系统。
  - 首次设置第二页的直连表单读取成功后不会自动跳过后续步骤，仍需完成学期日期与作息设置；当前课表页面不提供校历第一周日期，需在课程表页手动设置「开学日期」，未设置时会先跳到最早有课的一周。
  - 网页登录页读取失败或字段有偏差时，会在 `Download/DSH-Go/` 保存页面结构快照（去掉脚本、隐藏字段值和查询参数值）；文件只在本机、不联网、可删除。直连失败时可在课程操作页或直连弹窗改用网页登录入口。
  - **边界**：教务读取不会提交选课、退课、成绩修改等写操作，不伪造课程；专业管理系统与参考项目 `zfnew` 的新版正方接口不同。
- **教务中心（正方接口版）**：复用网页登录的教务会话查询成绩、考试安排、调课消息、空闲教室，全部只读；本校当前是「专业管理系统」，这组查询尚未适配，进入后会显示官方系统页面并提示暂不支持。
- **课表管理**：课程操作页的「课表管理」会展示全部课表，支持按当前/名称/最近获取排序，按来源筛选；卡片显示课表名称、当前标记、开学日期和总周数，可切换当前、重命名、删除（二次确认），也提供暂未开放的「新建课表」占位入口。删除当前课表时会自动选择剩余课表中最新的一张作为当前。
- **周网格编辑**：从课表管理点「编辑」进入该课表的周网格。顶部显示课表名、共 N 周和上一周/下一周切换；左侧是节次与上下课时间，表头为周一至周日（周末可按设置隐藏），保留午休/晚休分隔。点击空白格会先显示蓝色「＋」，再次点击进入新建课程；点击已有课程块会打开底部课程详情，详情右上角仍有「＋」添加入口。
- **课程表单与课程字段**：新建/编辑课程支持名称、多个上课时间段、上课周数、背景色、教室、教师、校区和来源；表单顶部为「取消 / 完成」，未填名称时不能完成。保存前会校验名称、结束节次不早于开始节次、周次格式、同课程内时间段重叠，以及与同一课表中其他课程的周次/节次冲突；取消不会写入，保存后会同步刷新当前课表、主屏、日历、小组件和课前提醒。
- **图片导入与手动校正**：从相册选择课表图片或点「试用示例」，用设备端 ML Kit 中文 OCR 和 `TimetableParser` 提取课程名、周次、星期、节次、教室。
  - 识别成功后保存为**一张新的独立课表**，不再提供替换/追加合并选项，也不会改动已有课表；已有当前课表时不会自动切换。识别有误时，在课表网格点课程查看详情并编辑，或在空白格/右上角 `+` 手动添加；OCR 原文为空、字段不完整时，会先做二值化与放大预处理重试，仍失败会显示 OCR 原文并提供手动添加入口。
  - 课程支持多个上课时间段、背景色和来源标记（教务同步 / 网页登录 / 图片导入 / 手动添加）。旧版 `courses.json` 会在首次读取时迁移为一张当前课表。

<details>
<summary><b>课表解析细节</b></summary>

- 支持周次写法 `2-15周`、`2-15全周`、`1-16周(单/双)`；
- 支持 `第1、6-19周` 这种只在末尾写「周」的写法，也兼容 `1周、6-19周`；
- 支持左侧「第一二节 / 第三四节」等中文节次行与「上午 / 下午」分组行；
- 同一单元格多门课（如第 5-6 节两门课）会按周次锚点拆成两门；
- 忽略教师行；教室与教师粘连（如 `教学楼B-303教室王瑶`）时只取教室；
- 清理行首装饰符、`G教学楼…` 的 OCR 噪声和课程名末尾的 `2节` 数量后缀；
- OCR 把相邻两列课程名合并成一行时，按 `2节` 分段拆回各列；
- 小图首次 OCR 前会先上采样到约 1600px，减少中文形近字误识别。

</details>

### 📚 学习

- **学习通待办**：只读聚合未提交作业（含截止时间）、未过期考试，以及通知中心里与签到、作业、考试等相关的通知，并可按类型筛选。
  - **密码登录**：输入手机号与密码；协议按 `xuexitong-cli` 的已实测接口（AES 加密参数、Cookie 会话保持）重写。账号密码不落盘，只保存会话 Cookie 与展示用姓名/学校。
  - **网页登录**：遇到验证码、扫码或二次校验时，点「网页登录」，在应用内打开学习通官方页面完成登录；检测到登录 Cookie 后自动返回并同步。
  - **去处理与回传**：点任务卡片上的「去处理」，会用已保存会话打开学习通官方页面；你在官方页面本人完成后返回 App，App 重新拉取待办并更新状态。通知类待办优先解析服务端 `attachment.att_web.url`，直接打开作业/考试作答页；失败时回退通知中心，仍可在右上角用外部浏览器打开。
  - **本地演示模式**：无需学习通账号即可用内置假数据查看界面；「标记完成」模拟“提交后服务端状态变为已完成”，并写入本机存储，会明确标注为演示。
  - **边界**：本项目不实现自动答题、代签到、自动提交作业；学习通只做只读同步，「完成」动作由你本人在官方页面完成。待办中的「签到」来自通知中心关键词归类，不保证覆盖所有临时签到。
  - **通知已读**：由用户点击卡片上的「标记已读」自行隐藏；本地已读不修改服务端，退出学习通会清空。课程作业列表和考试列表仍按服务端状态保留对应任务。
  - 学习通 Cookie 保存在应用私有存储，不上传到任何自建服务器。

### 📦 取件

- **取件主页**：顶部为「取件码」标题和关于按钮；标题下方「身份码取件」直接打开快递平台中心的第二个 Tab「身份码」，主体内嵌快递平台中心的「快递」分段。
- **五平台快递聚合**：聚合淘宝菜鸟、拼多多、京东、顺丰、如意邻里包裹与取件码；支持按取件码/运单号查询、待取件/运输中/已签收分段、扫描取件短信、通知栏取件码识别和包裹详情。
  - 运单号查询命中（含后 4 位验证）后会显示结果，由你选择「添加快递」或「暂不添加」；只有选择添加才写入跟踪列表。
  - 快递平台中心同时含 **快递 / 身份码 / 快递账号** 三个分段，取件页直接显示「快递」分段，不再保留旧的「主页 → 快递平台」两级入口。
- **平台身份码**：显示淘宝（菜鸟）与拼多多实时身份码，10 分钟倒计时、手动刷新、单击全屏亮码；身份码来自平台登录会话，需要先在「快递账号」登录对应平台，且请勿截图外传。
- **快递账号**：五平台登录/登出与登录态检测。
  - 淘宝：短信/网页登录；拼多多：扫码 + 二次验证；京东：网页/粘贴 `pt_key`；顺丰：短信 + 极验验证码；如意邻里：图形码 + 短信。
  - 会话使用 Android Keystore 的 `EncryptedSharedPreferences` 加密保存；V0.5.0 已移除抖音商城网页登录入口，旧的本机凭据不会恢复显示。
- **顺丰会话保活**：登录后启用 MIMP 会话保活（WorkManager 每 15 分钟探活 + 20 分钟 AlarmManager + 开机/校时补排）；失败或登出时自动取消。
- **权限与隐私**：扫描取件短信需要 `READ_SMS`；通知栏取件码需要到系统「通知使用权」手动开启（`CainiaoNotificationListenerService`）；两者都在你主动操作时使用，短信/通知文本仅在本机解析、不上传。

<details>
<summary><b>取件页实现与迁移说明</b></summary>

- 本机短信/JSON 解析输入卡和「已保存的取件码」列表已在 V0.3.1 移除；页面不再持有 `pickups` / `pickupResult` 状态，也不再读写 `pickups.json`。
- 标题只绘制一次，不存在重复 Text 或 overlay。
- 身份码只保留平台实时身份码（淘宝/拼多多）；本地手动登记和底部「身份码」Tab 已在 V0.5.0 删除。
- 未登录平台时显示空态和登录提示；包裹、取件码和身份码依赖对应平台账号。

</details>

### 🏠 生活

- **胖乖生活**：输入 11 位手机号并发送短信验证码登录；登录态和手机号加密保存，验证码不保存。
  - 页面读取 `/user/balance`（小票余额、积分、积分抵扣）和 `/goods/latestUsed`（`categoryCode=5` 的最近饮水设备）。
  - 点击设备的「启动」会弹出二次确认；确认后按社区客户端流程获取 SKU、设备详情、开通后付/位置预检、启动并轮询，最后读取本次订单的原价/小票/积分。启动会真实操作设备，可能产生费用或后付订单，本应用不会代你完成额外支付确认。
  - 设备列表来自最近使用记录，若为空请先在官方胖乖生活 App 中扫一次设备。
  - 参考 JUWP 接入服务端账单、远程结束用水、`order/sync`、积分抵扣、饮水完成/超时通知；删除无用的钱包 H5，小票充值改为打开胖乖官方支付宝小程序（商户号从最近饮水设备详情读取，读不到时只打开官方小程序首页），不写死商户号、也不接触支付密码。
- **云运动（只读）**：学校固定为合肥职业技术学院（`schoolId=122`，`https://sports.aiyyd.com:8000/`）；输入学号和密码登录后只调用查询接口。
  - 当前目标读取 `raTargetNum`、`qualifiedCount`、今日里程、当前任务/时段/最少打卡点；学期列表与跑步记录读取 `sumNumber`、`sumKm`、晨跑次数、每次跑步时间/里程/配速/合格状态。
  - 个人汇总与成绩接口 `/run/myInfoCrsRunInfo`、`/score/list` 的字段按原样展开；协议字段或加密方式可能随学校服务端更新而失效，登录/读取失败时页面会显示服务端返回的错误。
  - 登录只保存 token、学号和本机设备标识，不保存密码；模块没有开始、上传或结束跑步的接口。
- **银通物联**：只保留二维码支付官方网页版；一卡通充值、电费缴纳、洗澡扫码改为复制 `s.c1ns.cn` 短链并打开微信，在微信搜索页面粘贴搜索。此前尝试的微信明文 Scheme 被小程序拒绝（noaccess），当前 App 不再使用。
- **原生洗衣机**：参考 `pangguai-ios`，支持系统相机拍二维码后本地识别或手动输入机器码、最近洗衣机、套餐选择、下单、余额直接支付、支付宝/微信二维码与尝试直接拉起、支付状态查询、撤销未支付订单；V0.7.2 的「我的订单」也包含撤销按钮。洗衣机支付可能产生真实扣费，且接口变更或风控可能使流程失败。

<details>
<summary><b>生活模块的边界与待验证项</b></summary>

- 本工作副本没有真实胖乖生活、云运动、银通或洗衣机账号/设备，线上结果均未在真机验证。
- 胖乖饮水只支持最近使用的饮水类设备（`categoryCode=5`）；JUWP 没有绑定/添加新设备的接口，仍需先在官方 App 扫码用一次。淋浴功能按用户要求未实现。
- 洗衣机的支付宝/微信二维码、拉起支付和订单撤销未在真机验证；撤销只针对未支付订单。
- 云运动使用社区 3.6.x 协议参数（`version=3.6.6`、固定 SM4 信封）；若学校升级版本或更换登录路由，可能登录失败或字段缺失。
- 银通只保留二维码支付网页版，其他页面尚未适配；H5 登录/支付仍需真机验证，支付前请核对官方页面。

</details>

### 🧰 其他工具

- **自动检查更新**：进入主界面后每天最多自动读取一次项目 GitHub Pages 上的公开 `update.json`（`https://zhu-hgx.github.io/hezhi-campus-assistant/update.json`），按 `versionCode` 判断是否有新版本；请求不携带账号、课程、会话或设备标识。发现新版本会弹窗展示更新说明，确认后打开官网下载页，由你选择线路下载 APK 并交给系统安装器确认；不会自动下载或静默安装。也可以在右下角圆钮 →「关于 / 说明」中手动检查。
- **桌面小组件**：首次设置和设置页都提供添加课表 2×2 / 4×2 小组件的入口，带实时预览；使用系统原生添加，并针对 MIUI / HyperOS、ColorOS、OriginOS / Funtouch OS、MagicOS、HarmonyOS / EMUI、One UI 等桌面准备对应的权限或手动添加指引。
- **一键诊断**：任意页右上角 `i` →「关于」→「一键诊断」，收集应用版本/versionCode、设备与 Android 版本、系统 WebView 提供方版本、各模块登录态和网络可达性。
  - 显示学习通 Cookie 数量/登录 Cookie，以及教务、胖乖生活、云运动会话是否存在；只显示“已登录/未登录”和脱敏手机号/学号，不显示 token。
  - 并行探测基础网络、`i.chaoxing.com`、`notice.chaoxing.com`、`mooc1-api.chaoxing.com`、`userapi.qiekj.com`、`sports.aiyyd.com:8000` 的可达性。
  - 列出最近 40 条脱敏事件（学习通打开 URL 的主机/路径、网页加载失败、胖乖/云运动/学习通错误等），并给出排查建议。
  - 报告仅保存在本机、不自动上传；可复制为文本到剪贴板。最近事件中的 token、密码、验证码、Cookie、手机号会替换为 `***`，URL 查询串会去掉；外发前请自行检查。
  - 报告不包含完整异常堆栈或服务端未返回的错误 code，探测结果只说明设备侧可达性，不能替代真实账号验证；网络探测只产生少量无登录态请求，不修改账号或设备状态。
- **运行自检**：在「关于」页点「运行自检」（或「功能自检」按钮），自检使用 `filesDir/selftest/run-<时间戳>/` 隔离目录，不读取用户真实数据。
  - 加载内置示例课表 PNG → ML Kit OCR → 版面解析 → 与期望字段比对 → 保存并重新读取；
  - 本地演示模式：生成 5 条演示待办 → 对一条执行完成 → 状态变为已完成并重新读取；
  - 重新创建 `LocalStore` 实例读取剩余课表/演示待办，模拟重启后的持久化检查；
  - 教务：用合成正方 `kbList` 验证课表解析、周次合并与 `weeksLabel`，并校验 `webvpn<token>` 的已知值；不登录真实教务、不发送网络请求。
  - 自检报告可在面板中复制 JSON；学习通真实登录/提交、教务真实登录、平台取件和在线状态刷新不在自动自检范围内，需要你本人登录验证。
  - 受构建环境限制（Linux arm64、无法操作手机安装确认框），本工作副本的 APK 真机自检仍需安装后执行。

---

<a id="build"></a>

## 🛠️ 源码构建

**前置环境**：JDK 17、Android SDK Platform 35、build-tools 35.0.0、Gradle 8.11.1、Kotlin 2.0.21；Android Studio 版本 `TODO：待补充`。当前仓库未提交 Gradle Wrapper，以下命令使用本机 Gradle 8.11.1。

```bash
git clone https://github.com/zhu-hgx/hezhi-campus-assistant.git
cd hezhi-campus-assistant

export ANDROID_HOME=/你的/android/sdk
export JAVA_TOOL_OPTIONS=-Djava.net.preferIPv4Stack=true

gradle testDebugUnitTest assembleDebug
# 或
gradle assembleRelease
```

- `local.properties` 中的 `sdk.dir` 需改成你的 Android SDK 路径。
- 依赖仓库在 `settings.gradle.kts` 中默认使用阿里云 Google / Maven 镜像，可自行换回 `google()` / `mavenCentral()`。
- 本机是 arm64，而 SDK 的 `aapt2` 只有 x86_64；`gradle.properties` 设置了 `android.aapt2FromMavenOverride=/opt/android-sdk/custom-aapt2/aapt2`。普通 x86_64 开发机请删除该行。
- release 当前使用调试密钥签名，便于个人安装和覆盖升级；公开分发前请替换为正式签名。
- 单元测试目前 73 项，覆盖课表 OCR/版面解析、真实课表夹具、ML Kit 宽松周次、学期周与按周计算、教务直连协议与学期映射、学习通页面/JSON 解析、本地 JSON 持久化、Liquid Glass 底栏引擎、云运动协议和弹窗时间推算等；结果与历史证据在 `docs/evidence/`。
- 构建完成后可在 Android Studio 中运行，或使用 `adb install -r app/build/outputs/apk/debug/app-debug.apk` 安装 Debug 包；Release 产物在 `app/build/outputs/apk/release/`。

**模块与可替换项**

- `app/src/main/java/com/hezhi/assistant/`：主工程源码。`timetable` 负责 OCR、版面解析、导入、预处理和周次计算；`academic` 负责教务 WebView 桥、WebVPN、正方解析器和教务中心；`learning` 负责学习通 API、页面解析和 Cookie 会话；`life` 包含胖乖生活、云运动只读查询和安全会话存储；`diagnostics` 负责一键诊断与脱敏事件日志；`selftest`、`data` 和 `ui` 分别承载隔离自检、本地存储、界面与 Liquid Glass 底栏。
- `app/src/main/java/com/fengkao/timetable/`：独立移植的快递平台中心数据层、UI、主题适配和顺丰保活代码，可按需替换为自己的实现；原始包名保留用于对照。
- `third_party/`：第三方许可证文本；`THIRD_PARTY_NOTICES.md` 记录完整来源与许可。`docs/` 包含参考分析、设计说明、验收记录和自检证据；`samples/`、`tools/` 包含样本与生成脚本。

<details>
<summary><b>目录结构</b></summary>

```text
hezhi-campus-assistant/
├── app/src/main/java/com/hezhi/assistant/
│   ├── timetable/      # OCR、版面解析、导入、预处理、周次/学期周计算
│   ├── academic/       # 教务 WebView 桥、WebVPN、正方解析器、教务中心
│   ├── learning/       # 学习通 API、页面解析、Cookie 会话、WebView 容器
│   ├── life/           # 胖乖生活、云运动只读查询与安全会话存储
│   ├── diagnostics/    # 一键诊断、脱敏事件日志
│   ├── selftest/       # 隔离目录回归自检
│   ├── data/           # 数据模型与 JSON 本地存储
│   └── ui/             # 设计系统、四个 Tab、关于/设置/自检
│       └── liquidglass/# Liquid Glass 悬浮底栏
├── app/src/main/java/com/fengkao/timetable/
│   ├── data/pickup/    # 五平台登录/快递/取件码/身份码/短信/通知（MIT 移植）
│   ├── ui/pickup/      # 快递与身份码页面、账号登录 UI（MIT 移植）
│   ├── ui/theme、ui/glass/  # 平台中心主题适配层
│   └── SfKeepAliveScheduler.kt  # 顺丰会话保活
├── app/src/test/       # JVM 单元测试
├── app/src/main/assets/# 合成课表样本、页面资源和期望字段
├── samples/            # 课表与平台样本
├── tools/              # 样本与图标生成脚本
├── docs/               # 设计、验收、证据和参考分析
├── third_party/        # 第三方许可证文本
├── LICENSE
├── THIRD_PARTY_NOTICES.md
└── README.md
```

> 本地开发用的 `reference/` 第三方参考快照不随仓库分发，上游项目链接见下方的开源许可与致谢。

</details>

<details>
<summary><b>构建与依赖版本</b></summary>

- Kotlin `2.0.21`、Android Gradle Plugin `8.7.3`、Compose BOM `2024.12.01`；
- ML Kit 中文文字识别 `16.0.1`、OkHttp `4.12.0`、ZXing core `3.5.3`；
- `security-crypto 1.1.0`（平台会话加密）、`webkit 1.12.1`、`kotlinx-serialization-json 1.7.3`、`coil-compose 2.6.0`、`work-runtime-ktx 2.10.0`（顺丰会话保活）；
- `jsoup 1.18.3`（旧版正方 HTML 课表解析）、`bcprov-jdk18on 1.77`（云运动 SM4-ECB 解密）；
- 其他第三方许可见 `THIRD_PARTY_NOTICES.md`。

</details>

### 界面与设计参考

界面参考 [komako-workshop/stringers](https://github.com/komako-workshop/stringers)（MIT）中的 iOS 26 Liquid Glass 设计规范，并针对 Android 与中文信息密度做了适配：Air 网格浅色背景、近白内容卡片、墨色主文字、钛灰次级文字、玉绿色正向状态、26dp 卡片圆角、胶囊按钮和系统字体；玻璃材质只用于底栏、圆形按钮等薄控制层，不把内容卡片做成玻璃，也不使用大面积紫色渐变、堆叠阴影或无意义 emoji。

四个 Tab 使用统一的固定标题区、20dp 内容边距、18dp 白色卡片、2dp 阴影、1dp 细边框和 12dp 圆角按钮，取件页也沿用同一套 `HezhiPageTokens`（按钮高度 46dp）。

快递平台中心是刻意保留的例外：整模块沿用 nigong-HAUTers 的界面与深藏青强调色（`#174B8E`），仅在 Activity 外壳、主题适配和玻璃卡片实现处接入本应用。相关设计说明见 `docs/UI_DESIGN.md`。

Liquid Glass 悬浮底栏参考 [Stringers Motion 的 Expo 样例](https://stringers.io/motion/code/expo/liquid-glass-floating-tabbar.tsx)：64dp 高的半透明胶囊、Air 蓝/薄荷/暖银折射场、选中胶囊、按下/拖动时抬起 1.3x 放大镜与轻微色散边缘，四个 Tab 的图标/标签保持原导航含义；系统关闭动画时回退到静态玻璃底栏。实现上用 Compose Canvas 多层玻璃重建，没有引入 Expo/Skia 运行时依赖；没有搬入演示页的假 feed、+ 抽屉和 11 个编辑工具。弹簧、时序参数和性能取舍见 `docs/LIQUID_GLASS_TAB_BAR.md`。

---

<a id="privacy"></a>

## 🔒 隐私与安全

- **本地优先**：应用不设自建后端，课程表、学习通待办、快递与身份码、胖乖生活、云运动等数据仅在用户触发时由本机直连对应官方服务；课程、账号、token、密码和验证码不上传到自建服务器。
- **自动更新检查**：启动后每天最多请求一次项目 GitHub Pages 上的公开版本信息 `update.json`，只读取版本号、更新说明和下载页地址，不携带账号、课程、会话或设备标识；手动检查更新也是同类只读请求。应用不会自动下载或静默安装 APK。
- **首次启动同意**：首次启动（以及隐私说明或免责声明内容更新后的下一次启动）会先展示两份说明，至少阅读 5 秒并滑到底部后才能同意；选择不同意会退出应用。当前说明内容的哈希只保存在本机，内容不变不会重复弹出。
- **会话与 Cookie**：直连教务的学号、密码和会话 Cookie 使用 Android Keystore（`EncryptedSharedPreferences`）加密保存，可在课程表中清除；学校网页登录的教务 Cookie 由系统 WebView 保存；平台中心、胖乖生活、云运动的登录态/会话和手机号使用 Android Keystore 加密保存；学习通只保存应用私有存储中的会话 Cookie 与展示用姓名/学校，不保存账号密码。
- **只读模块**：教务同步/教务中心、学习通待办、云运动和一键诊断网络探测均只读，不提交选课、退课、成绩修改、答案、签到或跑步记录。
- **需要用户确认的操作**：胖乖生活启动设备、原生洗衣机下单/支付、银通物联支付等会先弹出二次确认，可能产生真实费用；应用不会代你完成支付确认，也不会自动提交作业或签到。
- **最小权限**：仅在对应功能操作时按需申请或打开权限；短信和通知文本只在本机解析、不上传。
- **备份**：应用在清单中设置 `android:allowBackup="false"`，不参与系统云备份。

<details>
<summary><b>权限使用说明</b></summary>

- `INTERNET` / `ACCESS_NETWORK_STATE`：同步课表、学习通、快递、生活服务、更新检查及诊断网络探测所必需。
- `READ_SMS`：仅在你主动点击「扫描取件短信」并授权后，用于本地提取取件码；不开启也能通过平台账号同步取件信息。
- 通知使用权：仅在你主动开启后，由 `CainiaoNotificationListenerService` 在本地识别通知栏取件码。
- `POST_NOTIFICATIONS` / `SCHEDULE_EXACT_ALARM`：用于课程提醒、通知栏倒计时等本地提醒；可按需授权。
- `RECEIVE_BOOT_COMPLETED`：用于开机后补排提醒和保活任务。
- `allowBackup="false"`：应用不参与系统云备份；卸载/清除应用数据会删除本地保存的课表、登录态和设置。

</details>

<details>
<summary><b>已知限制与待真实验证项</b></summary>

- **教务同步**：学校实际使用「专业管理系统」（`/edu_major/` 的 `.do` 页面），不是新版正方 `/jwglxt`。WebVPN token 链路必须带 `zygl.htc.edu.cn:9080` 端口；学号密码直连已在开发环境用真实账号验证登录与学生课表读取。若 CAS 登录表单、`.loginbox/#com_from` 结构或课表 HTML 表格改版，直连和网页读取可能失败；届时请使用「网页登录获取课表」备用入口，并反馈登录页截图和最终 URL。
- **教务中心**：成绩/考试/调课/空教室仍是按 `zfnew` 新版正方接口写的只读查询，对当前「专业管理系统」未适配，进入后显示官方页面并提示暂不支持。
- **真实账号验证缺口**：本工作副本没有真实学习通、快递平台、胖乖生活、云运动账号，也没有短信/通知样本和动态身份码；相关协议来自公开开源项目的实现，尚未做真实账号线上回归。真实课表图片已用于宿主 OCR 夹具回归，Android ML Kit 真机识别仍需确认；平台改版时界面应显示错误而不是崩溃。
- **不自动提交**：为避免代签、代答、代交作业，待办只读聚合并提供官方页面入口；服务端完成状态由你在官方页面完成后刷新，演示模式使用本地模拟。
- **OCR**：真实照片可能因反光、倾斜、手写、花体字需要人工校正；当前预处理包含灰度、阈值二值化和放大，未实现自动倾斜校正。用户提供的「26建工转段班」课表结构问题已修复并纳入 15 门课程的夹具回归；字符级误识别仍可能需要手动编辑。
- **学习通**：签到来自通知中心关键词归类，不保证覆盖所有临时签到；正式签到请在官方页面完成。`attachment` 内 `att_web.url` 存在多种 JSON/HTML 形态，若学校下发新格式会回退通知中心，页面白屏时可用右上角「在浏览器打开」并手动复制一键诊断报告反馈。
- **一键诊断**：报告来自本机脱敏事件与只读网络探测，不包含完整异常堆栈和服务端未返回的错误 code；探测结果只代表设备侧可达性，不能替代真实账号验证；探测只产生少量无登录态请求，不修改账号或设备状态。
- **胖乖生活**：登录、余额、最近饮水设备、服务端账单、远程结束用水、`order/sync` 结算和原生洗衣机已接入，但本工作副本没有真实账号、设备或洗衣机，线上结果全部未验证。饮水只支持最近使用的饮水类设备（`categoryCode=5`）；JUWP 没有绑定/添加新设备接口，仍需先在官方 App 扫码用一次。洗衣机支付用余额直接扣，支付宝/微信生成二维码或尝试拉起 App，未在真机验证；撤销只针对未支付订单。钱包/充值 H5 因白屏已删除；小票充值改为打开胖乖官方支付宝小程序，商户号从最近饮水设备详情读取，读不到时只打开官方首页，该链路未真机验证；淋浴按用户要求不做；启动和洗衣机支付可能产生真实扣费。
- **云运动**：使用社区 3.6.x 协议参数（`version=3.6.6`、固定 SM4 信封）与学校 `schoolId=122`；只读接口的真实返回未在本机验证。`score/list` 的个人汇总/成绩字段按原样展开；若学校升级或更换登录路由，可能登录失败或字段缺失；模块没有任何开始/上传/结束跑步的提交接口。
- **银通物联**：只保留二维码支付官方网页版；一卡通充值、电费缴纳、洗澡扫码改为复制 `s.c1ns.cn` 短链并打开微信搜索。我们此前尝试的微信明文 Scheme 被小程序拒绝（noaccess），需要管理员后台开启，当前 App 已不使用；其他学校页面未适配，H5 登录/支付仍需真机验证。
- **平台中心**：五平台包裹/身份码、短信与通知识别、顺丰保活均需授权的平台账号或系统权限；淘宝/拼多多/京东/顺丰/如意邻里的接口、拼多多 anti-content、顺丰极验可能随官方 App 更新而失效。快递账号登录态用 Android Keystore 加密存储，但本工作副本没有测试真实账号，也没有真机验证安卓权限与通知监听流程。
- **顺丰保活**：启用后会产生后台网络请求和约每 15~20 分钟的定时唤醒，没有真实账号时不会启动网络请求；真机上的耗电、厂商后台限制表现尚未验证。
- **液态玻璃底栏**：参考样例的 SKSL/Reanimated 演示页无法在原生 Compose 工程直接运行；当前实现用 Compose Canvas 多层玻璃、放大镜和色散边缘重建，未做真实背景采样折射，也没有搬入演示页的假 feed、+ 抽屉和 11 个编辑工具。弹簧/时序参数按参考原值移植，但 60fps 手感、触觉反馈和系统“移除动画”回退仍需真机确认；降级路径见 `HezhiApp.kt`。
- **首次启动同意与小组件兼容**：同意页和小组件入口已通过编译与单元测试，但当前环境没有可操作的真机，滑到底部/倒计时/退出流程以及 OPPO、vivo、小米、荣耀、华为、三星等桌面的系统弹窗、权限页和手动添加入口尚未逐机型实机验证。
- **APK / 构建环境**：release 目前在本地使用调试密钥签名（可安装、可覆盖升级，但不适合公开商店分发）；最低 Android 8.0（API 26），依赖 ML Kit 中文 OCR 打包模型。当前工作副本在 arm64 Ubuntu 上完成 APK 编译和 JVM 单测，但无法操作手机安装确认框，因此真机自检尚未在本会话执行。

</details>

### 开源许可与致谢

本项目源码采用 [MIT License](LICENSE)，依赖与第三方声明见 `THIRD_PARTY_NOTICES.md`。

本项目功能灵感来源和 V0.2 快递平台中心代码来源为 [nigong-HAUTers](https://github.com/zzhouse666/nigong-HAUTers)（MIT）：移植了其 V1.0.20 的 `data/pickup/**`、`ui/pickup/**`、PDD 反 anti-content 资源、顺丰极验资源与顺丰保活相关逻辑；保留了原包名 `com.fengkao.timetable` 以便对照。按本应用需要适配了 Activity 宿主与顶部三分段入口、主题适配层、`AppLog` 去掉 `BuildConfig` 依赖、FileProvider 与权限/清单组件，以及从参考工程拆分的 `SfKeepAliveScheduler`。课表按周切换、设置开学日期和本周定位也参考了原项目；校园地图、宿舍电费、校园网自动认证、NIT 教务/CAS 直连、桌面小部件、校园日历/天气等强依赖河南工业大学的功能没有移植到本项目。其许可证文本在 `third_party/nigong-HAUTers-LICENSE.txt`。

其他参考资料：

- [SchedR](https://github.com/Alansmaolt/SchedR)（MIT）：校园助手模块布局、学习通、取件与身份码参考；
- [xuexitong-cli](https://github.com/DanMo661/xuexitong-cli)（MIT）：学习通只读接口协议；
- [Stringers](https://github.com/komako-workshop/stringers)（MIT）：UI 风格与设计规范；
- [Stringers Motion — Liquid Glass Floating Tab Bar](https://stringers.io/motion/code/expo/liquid-glass-floating-tabbar.tsx)：悬浮底栏的弹簧、阻尼、展示时序与缓动参数来源；
- [whliao5am/zfnew](https://github.com/whliao5am/zfnew)（MIT）：新版正方教务只读查询接口参考；
- [ship-it-sign/yunyundong](https://github.com/ship-it-sign/yunyundong)（MIT）：云运动只读查询的签名、SM4 信封和学校服务地址参考；
- [xingchentye/PangGuaiReCore](https://github.com/xingchentye/PangGuaiReCore)（MIT）与 [wzs0512/qiekj-android](https://github.com/wzs0512/qiekj-android)：胖乖生活登录、余额、最近设备和设备启动流程的协议参考；
- 胖乖生活的开水/远程控制功能参考 JUWP，原生洗衣机参考 `pangguai-ios`。

---

<a id="changelog"></a>

## 📄 更新日志

### V0.12.0

- 课程表改造为多课表：支持课表管理、切换当前课表、重命名、排序/来源筛选和删除确认；旧版 `courses.json` 自动迁移为一张当前课表。
- 新增课表周网格编辑：点击空白格添加课程、点击课程查看底部详情、右上角添加入口、新建/编辑表单、删除二次确认和「取消不保存」。
- 课程支持多个上课时间段、背景色、校区和来源标记；保存前校验必填项、节次顺序、周次格式以及同课表内的周次/节次冲突。主屏、日历、桌面小组件和课前提醒已适配多时段与当前课表。
- 学号密码直连、网页登录、图片导入和示例导入每次成功都新建独立课表，不合并、不替换已有课表；已有当前课表时不会自动切换。
- 新增自动检查更新：启动后每天最多读取一次项目 GitHub Pages 的公开 `update.json`，发现新版本弹窗并打开官网下载页；右下角圆钮 →「关于 / 说明」也可手动检查。安装仍由系统安装器确认。
- 隐私说明补充自动更新检查的网络访问和最小化数据读取说明；升级后首次启动会重新确认。
- 单元测试目前 73 项，新增课表规则、多课表迁移/持久化和更新清单解析测试。

### V0.11.0

- 首次设置第二页改为输入学号和学校统一身份认证密码，经 WebVPN/CAS 直连读取「专业管理系统」当前学期课表。
- 课程操作页新增「学号密码获取课表」；保留「网页登录获取课表」作为直连失败时的备用入口。
- 直连登录的学号、密码与会话 Cookie 使用 Android Keystore 加密保存；会话失效时可用保存的密码自动重登，可在直连弹窗清除教务登录会话与保存的密码。
- 隐私说明与免责声明同步更新（说明教务直连密码的本地加密保存），升级后首次启动需要重新同意。
- 新增 3 项教务直连协议、密码字段与学期映射单元测试。

### V0.10.0

- 首次启动增加《隐私说明与免责声明》同意页；至少阅读 5 秒并滑到底部后才能同意，不同意可选择退出。
- 首次设置新增「桌面小组件」步骤；设置页新增「添加桌面小组件」和「隐私说明与免责声明」入口。
- 课表 2×2 / 4×2 小组件增加实时预览和系统原生添加，补充 MIUI / HyperOS 桌面快捷方式权限引导、OPPO / vivo / 荣耀等桌面的手动添加说明与小组件选择器预览图。

历史版本见 [GitHub Releases](https://github.com/zhu-hgx/hezhi-campus-assistant/releases)。
