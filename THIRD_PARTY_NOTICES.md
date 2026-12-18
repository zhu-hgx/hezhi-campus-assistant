# 第三方开源组件与出处

本应用以 MIT 许可证发布（见 `LICENSE`）。以下项目按各自许可证使用；其中
`nigong-HAUTers` 的部分代码被直接移植进本仓库，特此列出并保留其许可证文本。

## nigong-HAUTers（MIT）

- 项目：<https://github.com/zzhouse666/nigong-HAUTers>
- 版本：V1.0.20（本仓库保存源码快照于 `reference/nigong-HAUTers/`）
- 许可证：MIT，版权声明见 `reference/nigong-HAUTers/LICENSE` 与
  `third_party/nigong-HAUTers-LICENSE.txt`。
- 被移植的主要内容（原包名 `com.fengkao.timetable` 保持不变）：
  - `app/src/main/java/com/fengkao/timetable/data/pickup/**`：五平台适配器、模型、
    登录/会话仓库、凭据加密存储、SMS/通知取件码提取、网络层；
  - `app/src/main/java/com/fengkao/timetable/ui/pickup/**`：`ExpressScreen`、
    `IdCodeScreen`、`PickupAccountScreen`、对应 ViewModel、拼多多/WebView 登录弹窗、
    `CaptchaActivity`、条码渲染与平台品牌色；
  - `app/src/main/assets/pdd/*`、`app/src/main/assets/sf_geetest.html`；
  - `app/src/main/java/com/fengkao/timetable/util/AppLog.kt`；
  - 顺丰 MIMP 会话保活逻辑（原在 `TimetableApp.kt`，拆分移植为
    `SfKeepAliveScheduler.kt`）。
- 为本应用做的修改：补充 Activity 宿主、顶部三分段入口、主题适配层、FileProvider、
  `CaptchaActivity`/通知监听服务/保活 Receiver 的清单声明、短信与开机补排权限、
  `AppLog` 去掉参考工程的 `BuildConfig` 引用，并接入本应用的 `HezhiApplication`、
  `MainActivity`；未照搬的原项目功能（NIT 教务/CAS、校园地图、宿舍电费、校园网、
  桌面小部件、提醒等）不在本仓库内运行。
- 本应用的课表按周切换/开学日期来自原项目的产品思路，但为基于本应用 `Course` 模型的
  独立实现（`CourseWeeks.kt`），不是直接复制原课表 UI 代码。

## 其他参考项目

- **[whliao5am/zfnew](https://github.com/whliao5am/zfnew)（MIT）**：V0.4.0 教务直连的
  新版正方只读接口参考（课表、成绩、考试、调课消息、空闲教室、校历）。源码快照保存在
  `reference/zfnew/`，许可证为 `reference/zfnew/LICENSE`。本应用按其接口路径/参数与
  返回字段，用 Kotlin 重写了解析器与查询请求，没有直接运行其 Python 代码。
- SchedR（MIT）：校园助手模块布局、学习通/取件/身份码产品参考。源码快照与许可证在
  `reference/SchedR/`。
- xuexitong-cli（MIT）：学习通只读协议参考。源码快照与许可证在
  `reference/xuexitong-cli/`。
- Stringers（MIT）：主界面 Apple Liquid Glass 设计规范参考。源码快照与许可证在
  `reference/stringers/`。
- Stringers Motion — Liquid Glass Floating Tab Bar：<https://stringers.io/motion/code/expo/liquid-glass-floating-tabbar.tsx>。
  本应用 V0.3.0 的悬浮底栏在 `LiquidGlassEngine.kt` 中逐项对照其弹簧刚度/阻尼、
  240Hz 子步积分、5.5s 自动演示时序和 `smooth()` 缓动，并以 Compose 原生绘制重建视觉；
  没有引入其 React Native Skia/Reanimated 运行时依赖。上游样例快照与来源说明在
  `reference/stringers-motion/`。相关许可按 Stringers 项目 MIT 许可保留。
- **[ship-it-sign/yunyundong](https://github.com/ship-it-sign/yunyundong)（MIT）**：
  V0.5.0 云运动只读查询的 3.6.x 请求头、签名、SM4 信封与学校服务地址参考。
  本应用重新实现了 Kotlin 客户端与解密，只保留查询接口，不包含任何跑步提交逻辑。
- **[xingchentye/PangGuaiReCore](https://github.com/xingchentye/PangGuaiReCore)（MIT）**
  与 **[wzs0512/qiekj-android](https://github.com/wzs0512/qiekj-android)**：
  V0.5.0 胖乖生活登录、余额、最近设备与启动流程的协议参考。请求签名、接口顺序与
  默认后付流程以 Kotlin/OkHttp 重新实现，未运行 Go 内核或原 Android 工程。

## 主要第三方库

- AndroidX / Jetpack Compose / Material 3、Lifecycle、WorkManager（Apache-2.0）
- Google ML Kit 中文文字识别（Google APIs Terms / ML Kit SDK Terms）
- OkHttp、Okio（Apache-2.0）
- ZXing core（Apache-2.0）
- kotlinx.serialization（Apache-2.0）
- AndroidX Security Crypto（Apache-2.0）
- AndroidX WebKit（Apache-2.0）
- Coil（Apache-2.0）
- Jsoup（MIT）：V0.4.0 旧版正方 HTML 课表表格解析
- BouncyCastle bcprov-jdk18on 1.77（Bouncy Castle Licence）：云运动 SM4-ECB 加解密
- Kotlin / Kotlin Coroutines（Apache-2.0）

## 学校 WebVPN 地址算法

V0.4.0 的 `WebVpnToken.kt` 实现的是学校 WebVPN 网关前端公开下发的地址包装规则：
`webvpn<token>` 中的 token 为 `AES-128-CBC(host, key, iv)` 十六进制密文，key/iv 与
网关 `bundle.debug.js` 中一致。算法用于生成学校教务服务入口和把校内重定向改写成
网关地址；没有引入网关代码或任何第三方扩展代码。网关升级时该规则可能变化。

完整依赖版本见 `app/build.gradle.kts` 与 Gradle 解析结果。
