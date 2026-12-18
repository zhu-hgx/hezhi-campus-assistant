# 参考项目分析（步骤 1）

本项目的“其他学校开源助手”参考仓库最早为 **SchedR**（天津工业大学校园助手，MIT），
同时参考了 **xuexitong-cli**（学习通只读协议客户端，MIT）、
**Stringers**（UI 设计规范库，MIT）与 **nigong-HAUTers**（河南工业大学校园助手，
MIT）。2026-12-17 更新时，nigong-HAUTers 已公开 V1.0.20 完整 Kotlin 源码，本次
取件码/快递身份码更新直接以其 `data/pickup`、`ui/pickup` 为参考并移植。
V0.4.0 另以 **whliao5am/zfnew**（MIT，新版正方教务只读接口）为参考实现教务同步与
教务中心。各参考源码快照已保存到：

> V0.5.0 已删除抖音商城网页登录与本地手动身份码；本文下面关于这两项的记录是历史
> 基线分析，不代表当前版本仍有对应入口。胖乖生活与云运动只读的参考来源见
> `THIRD_PARTY_NOTICES.md`。

- `reference/SchedR/`
- `reference/xuexitong-cli/`
- `reference/stringers/`
- `reference/nigong-HAUTers/`（V1.0.20 源码快照）
- `reference/zfnew/`（新版正方只读接口源码快照）

> V0.1.0 时仅能读取 nigong-HAUTers 的 README 与发布 APK，没有反编译 APK，只把它作为
> 产品灵感。V0.2.0 时上游已开源完整源码（MIT），因此本次合法移植了快递平台相关代码；
> 移植范围、修改和未搬功能见本文件第 6 节与 `THIRD_PARTY_NOTICES.md`。

## 1. SchedR（主要参考项目）

### README 摘要

- 定位：天津工业大学（TGU）校园助手，Android 原生（Kotlin + Jetpack Compose）。
- 主要能力：课表/教务同步、空教室、成绩与考试、学习通登录/通知/作业原生页作答、
  座位预约、U净洗衣饮水、宿舍电费、快递身份码聚合、短信取件码、桌面小组件、
  好友课表、备份恢复等。
- 来源：基于 `f3ngka0/youwu`（MIT）修改；快递模块移植自
  `njpemo/MaShangQu-APP`（MIT）。
- 许可证：MIT；README 另有“仅个人学习研究非商业使用”的使用声明。

### 目录结构（与本项目相关的部分）

```text
reference/SchedR/
├── README.md
├── LICENSE
├── gradle/libs.versions.toml          # 依赖版本清单
├── app/
│   ├── build.gradle.kts               # Android 依赖
│   └── src/main/java/
│       ├── com/schedule/rachelding/
│       │   ├── data/xuexitong/        # 学习通：API / Cookie / 作业 / 通知
│       │   ├── data/pickup/           # 身份码入口
│       │   ├── data/local/            # 课表本地缓存
│       │   └── ui/schedule, ui/xuexitong, ui/glass
│       └── com/aggapp/
│           ├── app/sms/SmsCodeExtractor.kt   # 短信取件码
│           ├── platform/{taobao,pdd,jd,sf,ryll}/  # 各平台身份码/包裹
│           └── app/ui/ExpressScreen.kt       # 快递页面
└── docs/ screenshots/ scripts/ tests/
```

### 依赖清单（gradle/libs.versions.toml 摘要）

- Android Gradle Plugin **8.13.2**，Kotlin **2.4.10**，Compose BOM **2025.12.01**。
- Compose Material3、Navigation Compose、DataStore、WorkManager。
- OkHttp **4.12.0**、Jsoup **1.18.3**、kotlinx.serialization **1.11.0**。
- CameraX、ZXing core、Coil、security-crypto、browser/webkit。
- 第三方液态玻璃视觉：`io.github.kyant0:backdrop`、`shapes`。
- minSdk 26，compileSdk 36。

### 已有功能模块清单（按本项目关注度筛选）

| SchedR 模块 | 代码位置 | 实现方式 |
| --- | --- | --- |
| 课程表/教务 | `data/ScheduleRepository.kt`、`data/UrpCourseParser.kt`、`data/Wzzy*.kt`、`ui/schedule/` | 直连教务页面解析课程、画布排课、缓存、桌面组件 |
| 空闲教室/成绩/考试 | `ui/freeclassroom/`、`ui/stats/`、`data/model/ExamSchedule.kt` | 教务接口+解析 |
| 学习通 | `data/xuexitong/XuexitongApi.kt`、`XuexitongCookieJar.kt`、`XuexitongCrypto.kt`、`data/xuexitong/homework/*`、`ui/xuexitong/*` | AES 加密登录、CookieJar 会话、通知中心、作业列表与原生页作答 |
| 快递身份码 | `data/pickup/IdentityCode.kt`、`com/aggapp/platform/{taobao,pdd,jd,sf,ryll}/*`、`ui/ExpressScreen.kt` | 登录各平台接口聚合包裹、动态身份码、跳转官方 App 身份码页面 |
| 短信取件码 | `app/sms/SmsCodeExtractor.kt` | 读取短信，用“取件码/提货码/凭码”引导词和柜机编号格式正则提取；原文只存本地 |
| 其他 | U净、座位预约、电费、好友课表、备份、小组件 | 与本次目标四功能关系较小，未作为重点 |

### SchedR 的缺口（与目标功能对照）

- 没有“图片导入课程表”的 OCR/版面解析；课程主要来自教务接口/手动排课。
- `SmsCodeExtractor` 只抽出取件码、快递公司、驿站，**没有单独的货架号字段**。
- 快递身份码依赖各平台 App/接口的登录态动态获取，不是“用户手动登记并本地持久化”的模型。
- 学习通包含完整的作业作答提交；本项目出于只读与用户本人操作原则，不复刻自动/代提交，
  只把“去处理”入口打开到官方页面。

## 2. xuexitong-cli（学习通协议参考）

### README 摘要

- 学习通（超星）只读命令行 + MCP Server + 桌面小助手。
- 工具：登录、个人资料、课表/.ics、课程列表、资料/下载、作业列表、作业详情、
  作业截止看板、考试列表、章节任务点、通知、云盘。
- 声明全部为 GET/查询语义，**不提交表单**，不提供自动签到/刷课/答题。
- 许可证：MIT（Wu Jiale）。

### 目录结构与依赖

```text
reference/xuexitong-cli/
├── README.md
├── LICENSE
├── requirements.txt        # requests, pycryptodome, mcp, PySide6(桌面助手)
├── pyproject.toml
├── xuexitong_mcp/
│   ├── client.py           # 登录/会话/课程/作业/考试/通知等只读接口
│   ├── server.py
│   ├── cli.py
│   └── weekgrid.py
└── assistant/ tests/ docs/
```

### 本项目使用到的参考实现

| 目标能力 | xuexitong-cli 对应实现 | 本项目落点 |
| --- | --- | --- |
| 登录与会话 | `client.py` → `aes_encrypt`、`login`、`ensure_login`、`_save_cookies` | `learning/ChaoxingApi.kt`、`SessionStore.kt` |
| 课程与作业 | `fetch_courses`、`fetch_homework`、`fetch_homework_detail`、`fetch_deadline_overview` | `learning/ChaoxingParsers.kt`、`ChaoxingApi.kt` |
| 考试/通知 | `fetch_exams`、`parse_exam_rows`、`fetch_notices` | `learning/ChaoxingParsers.kt`、`ChaoxingApi.kt` |
| 网络/风控 | 登录 Cookie 持久化、超时重试；README 建议不要高频轮询 | 只读拉取，用户主动刷新；不轮询、不自动签到 |

> xuexitong-cli 的 Python 源码没有被直接导入进 Android；本项目按它的已实测协议
> 用 Kotlin/OkHttp 重写，便于集成到原生 App。

## 3. Stringers（UI 设计参考）

### README / 结构摘要

- 面向 AI 编程智能体的移动 App 设计 Skill 库：300+ 套 `DESIGN.md` 设计系统、
  动效、付费墙、ASO、提审预检等。
- 与本项目相关的是 `design-md/apple/DESIGN.md`（“iOS 26 Liquid Glass”）及
  `design-md/things-3/DESIGN.md` 的列表/排版纪律。
- 本项目**只读取并使用设计规范**，没有复制 Stringers 品牌资产或代码；
  MIT 许可证留存于 `reference/stringers/LICENSE`。

### 应用到本项目的设计要点

- Air 网格背景 + 近白内容卡片；玻璃只用于底栏/圆形按钮这类薄控制层；
- 墨色主文字、钛灰次级文字、玉绿色仅用于“已完成/正向”；
- 26dp 卡片圆角、胶囊按钮、同心圆角内嵌；
- 系统字体（Android 的 Noto Sans CJK），中文标题保持 12sp 以上；
- 无大面积渐变、无紫黑 AI 风、无阴影堆叠。

详细 token 和适配说明见 [`UI_DESIGN.md`](./UI_DESIGN.md)。

## 4. 目标功能模块对照表

| 目标功能 | 参考项目对应模块 / 路径 | 参考实现方式 | 结论 | 本项目落点 | 说明 |
| --- | --- | --- | --- | --- | --- |
| **图片导入课程表** | SchedR 无对应模块（教务直连 + 画布排课）；xuexitong-cli 只有 API 课表，无图片 OCR | 参考项目无图片 OCR/版面解析 | **参考项目缺失需自实现** | `timetable/TimetableOcr.kt`、`TimetableParser.kt`、`TimetableImporter.kt`、`ui/screens/TimetableScreen.kt` | 使用 ML Kit 中文 OCR；解析星期表头、节次行、课程块；失败时自动二值化预处理重试；支持人工校正/手动添加 |
| **学习通待办** | SchedR `data/xuexitong/*`（AES 登录、CookieJar、通知、作业）；xuexitong-cli `client.py` | 账号密码 AES 登录、Cookie 会话、只读抓作业/考试/通知 | **需改造** | `learning/ChaoxingApi.kt`、`ChaoxingParsers.kt`、`SessionStore.kt`、`ChaoxingWebActivity.kt` | 只做待办聚合与官方页面入口；不自动提交；额外加入网页登录、验证码/扫码分支和本地演示模式 |
| **取件码** | SchedR `app/sms/SmsCodeExtractor.kt`、`ui/ExpressScreen.kt`；nigong-HAUTers `data/pickup/**` | 短信正则抽取取件码/快递公司/驿站；五平台包裹与取件码聚合 | **需改造** | `ui/screens/PickupScreen.kt`、`com/fengkao/timetable/ui/pickup/ExpressScreen.kt` | V0.3.1 合并为单页：取件主页直接内嵌快递平台的快递内容；不再实现本机短信/JSON 解析与已保存列表；新增「身份码取件」直跳 |
| **抖音商城账号（V0.3.2）** | 无（参考工程未接入买家订单） | 抖音买家订单无公开 OpenAPI；抖店 `/order/searchList` 需商家授权；买家 web 接口需 X-Bogus/msToken 签名 | **仅登录** | `data/pickup/platform/douyin/DouyinAdapter.kt`、`ui/pickup/DouyinLoginActivity.kt` | App 内网页登录 `douyin.com/jingxuan`，抓 `sessionid` Cookie 加密保存；订单/取件码接口待真机抓包后补 |
| **各种软件快递身份码** | SchedR `data/pickup/IdentityCode.kt`、`com/aggapp/platform/*`；MaShangQu-APP | 自动登录平台、聚合动态身份码，跳转官方 App | **需改造** | `identity/IdentityBarcodeGenerator.kt`、`ui/screens/IdentityScreen.kt` | 改为用户逐条登记 → 本地 JSON 持久化 → 查询/条码渲染/全屏出示；仅对淘宝/拼多多提供官方 App 深链 |

V0.2.0 更新：取件码/身份码在保留上表本机功能的基础上，新增移植自
nigong-HAUTers V1.0.20 的“快递平台中心”（五平台聚合、账号登录、短信/通知取件码、
淘宝/拼多多实时身份码）。上表记录 V0.1.0 基线选择，不代表 V0.2.0 仍只有手动能力。

## 5. 本机前置条件核对

| 前置条件 | 核对结果 |
| --- | --- |
| 至少一个其他学校开源助手源码目录 | 已在 `reference/SchedR/`（另有 xuexitong-cli、stringers、nigong-HAUTers） |
| 可运行技术栈环境 | 本机为 arm64 Ubuntu 24.04 + JDK 17；已安装 Android SDK platform 35、build-tools 35.0.0、Gradle 8.11.1、ML Kit 依赖；使用 qemu 运行 SDK 的 x86_64 aapt2 完成构建，详见 README |
| 课程表图片样本 | 用户已提供真实课表图片，保存于 `samples/timetable_real_sample.jpg`；宿主 OCR 夹具 `app/src/test/resources/user_timetable_ocr.tsv` 回归 15 门课程；另有合成样本 `samples/timetable_sample.png` |
| 学习通账号 | 工作副本中未找到账号凭据；实现真实密码登录 + 网页登录，并提供本地演示模式用于无凭据验证 |
| 快递平台账号 | 工作副本中未找到淘宝/拼多多/京东/顺丰/如意邻里账号；仅完成代码编译和宿主单元测试，未做真实登录回归 |
| 取件码样本 | 未找到用户提供的真实短信；已提供合成短信/JSON 样本 `samples/pickup_sms_samples.txt`、`samples/pickup_api_sample.json` |
| 身份码样本 | 未找到用户提供的真实动态身份码；已用虚构样例 `SampleData.IDENTITY_*` 进行本地回归，平台动态码未做真实账号验证 |

上述缺失项不会被伪装成“真实账号已通过”：学习通真实账号的登录、待办拉取和
官方页面完成后状态刷新，需要用户本人在 App 内输入凭据/完成验证码后验证。

## 6. nigong-HAUTers V1.0.20（V0.2.0 执行更新）

- 仓库：<https://github.com/zzhouse666/nigong-HAUTers>；本次更新时最新提交
  `7d1f06f8`、版本 V1.0.20、MIT；源码快照见 `reference/nigong-HAUTers/`。
- 对应 README：五平台快递取件码聚合（淘宝菜鸟、拼多多、京东、顺丰、如意邻里）、
  快递页“快递｜身份码”分段、本地短信/通知取件码、淘宝/拼多多身份码单击全屏与手动刷新；
  V1.0.19 修复拼多多快递读取、DD 前缀、10 分钟倒计时、淘宝安全验证兼容。
- 本项目移植：
  - 数据层 `data/pickup/**`（28 个文件：模型、各平台适配器、登录、加密存储、SMS/通知、
    网络、账号会话）。
  - UI 层 `ui/pickup/**`（12 个文件：ExpressScreen、IdCodeScreen、
    PickupAccountScreen、ViewModel、PDD/WebView 登录框、CaptchaActivity、
    BarcodeRenderer 等）。
  - `assets/pdd/module_8oxB.js`、`module_fbeZ.js`、`sf_geetest.html`。
  - `util/AppLog.kt`；顺丰保活（WorkManager、AlarmManager、Receiver）拆分为
    `SfKeepAliveScheduler.kt`。
  - 新增 `PickupCenterActivity` + 顶部“快递/身份码/快递账号”分段；原有“取件码”“身份码”
    两页顶部加入口卡；`HezhiApplication` 初始化 `PickupGraph`、`AppLog`、保活；
    `MainActivity.onResume` 轻量续期。
  - 补依赖：security-crypto、webkit、kotlinx-serialization-json、coil-compose、
    work-runtime-ktx、okhttp logging-interceptor；补权限/清单组件：READ_SMS、
    RECEIVE_BOOT_COMPLETED、通知监听 Service、CaptchaActivity、FileProvider、
    SF Receiver、WorkManager 组件。
- 额外移植的通用能力：课表按周切换、开学日期设置与本周定位（实现为本项目自己的
  `CourseWeeks.kt` + `TimetableScreen` + `LocalStore` 设置）。
- 未移植的参考功能：NIT 教务/CAS 直连、空闲教室/成绩/考试、校园地图与导航、宿舍电费、
  校园网自动认证、桌面小部件、课前提醒/笔记提醒、倒数日、高考/四六级等学校特定数据。
  这些功能或依赖河南工业大学数据源，或超出本次需求；如以后要搬，需先确认本校数据源。
- 验证边界：本次仅完成 Gradle 编译（Debug/Release）、22 项 JVM 单测、APK 构建/签名/
  manifest 检查；真实平台登录、风控验证、短信/通知权限、顺丰保活、实时身份码与
  Android 真机安装均未验证。详见 `docs/ACCEPTANCE.md` 的 V0.2.0 段。

## 7. whliao5am/zfnew 与学校统一认证（V0.4.0）

- 仓库：<https://github.com/whliao5am/zfnew>（MIT，默认分支 master）；源码快照在
  `reference/zfnew/`，许可证为 `reference/zfnew/LICENSE`。
- 参考内容：新版正方只读接口路径与参数，包括
  - 课表 `POST /kbcx/xskbcx_cxXsKb.html?gnmkdm=N2151`（`xnm`、`xqm`；返回 `xsxx` + `kbList`）；
  - 成绩 `POST /cjcx/cjcx_cxDgXscj.html?doType=query&gnmkdm=N305005`；
  - 考试 `POST /kwgl/kscx_cxXsksxxIndex.html?doType=query&gnmkdm=N358105`；
  - 调课消息 `POST /xtgl/index_cxDbsy.html?doType=query`；
  - 空闲教室 `POST /cdjy/cdjy_cxKxcdlb.html?gnmkdm=N2155`（学年/学期/周次/星期/节次位掩码）；
  - 校历 `GET /xtgl/index_cxAreaFive.html`（第一周第一天）。
- 本项目落点：
  - `academic/AcademicWebActivity.kt`：WebView 登录（学校统一认证）+ WebVPN 网关 SSO +
    页面上下文只读 XHR；
  - `academic/AcademicParsers.kt`：正方 JSON/旧版 HTML 课表、成绩、考试、消息、空教室、
    校历解析；周次合并与标准化；
  - `academic/AcademicUrls.kt`、`WebVpnToken.kt`：候选上下文根、接口参数和学校 WebVPN
    令牌/地址改写；
  - `academic/AcademicCenterActivity.kt`：成绩/考试/调课/空教室只读页面。
- 学校入口分析：
  - 用户给出的链接是 WebVPN 包装后的 `dl.htc.edu.cn/rod_cas_server/login`，service 为
    `https://zygl.htc.edu.cn:9080/edu_major/`；
  - `zygl.htc.edu.cn` 在校外无法解析，WebVPN 入口为
    `https://hfzy.vpn.htc.edu.cn:10443/https/webvpn<token>/edu_major/`；
  - 实测未登录访问该入口会 302 到 `/enlink/sso/login`，再 302 到学校统一认证 CAS；
  - `webvpn<token>` 中的 token 由学校网关前端 bundle 使用的 AES-128-CBC 生成（key/iv
    相同），已用网关页面里出现的 `dl.htc.edu.cn`、`tyht.htc.edu.cn`、`res.wx.qq.com`
    三组 token 反推并验证；`zygl.htc.edu.cn` 的 token 为
    `485c369d7b5cc56ea1d925b375b91fec`。
- 未验证边界：用户未提供学校账号密码，本工作副本没有在真实统一认证/WebVPN/教务上登录；
  以上仅验证了未登录时的 302 链、登录页可访问性和令牌算法。真实登录后的会话 Cookie、
  教务自身 CAS 跳转、接口返回字段是否需要学校版本适配仍需用户真机确认。详见
  `docs/ACCEPTANCE.md` 的 V0.4.0 段。

### V0.4.2 校正（学校实际系统不是新版正方）

- 用户给出并已在浏览器打开的官方课表入口：
  `https://hfzy.vpn.htc.edu.cn:10443/https/webvpn572a7565034aef8be495b150587afe12da814daa4ece43cdcce97b0975014de5/edu_major/stuMainPage.do`
  - token `572a…` 正好是 AES-CBC(`zygl.htc.edu.cn:9080`) 的结果；V0.4.0/V0.4.1 只对
    `zygl.htc.edu.cn`（无端口）计算，导致登录后 `ERR_CONNECTION_ABORTED`。已在
    `WebVpnUrls`/`AcademicDefaults` 改为对 `host:port` 计算，并作废旧会话标记。
- 页面是「专业管理系统」（Struts `.do`，`stuMainPage.do`；菜单
  `排课管理 > 课表 > 学生课表`），不是 zfnew 的 `/jwglxt` 新版正方。
  - `zfnew` 的 `kbcx/cjcx/kwgl/cdjy` 端点没有在 App 中用于本校；仅在检测到 `/jwglxt`
    等正方页面时保留自动查询逻辑。
  - 本校课表改为 WebView 内打开官方页面，用户进入「学生课表」后点「读取本页」，
    由 `AcademicParsers.parseSchedule` 解析当前页 HTML 表格；解析训练样本是用户截图
    对应的合成表格（课程名/周次/全周/教室/教师分行、相邻节次重复）和旧夹具。
  - 教务中心的成绩/考试/调课/空教室尚未适配该产品，README/ACCEPTANCE 已明确标注。
- 本次仅验证了正确 token 的未登录 302/CAS 链、单元测试与 Gradle 构建；App WebView
  内的真实页面渲染和真实课表解析仍需用户 0.4.2 截图/快照确认。
