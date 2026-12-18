# 任务步骤与验收记录

> 记录时间：2026-12-17（Asia/Shanghai）。本文件只写实际完成的验证，未完成的真机/真实账号
> 项目会明确标注，不用单元测试代替真机结论。

## V0.9.0 记录（银通入口重做、删除胖乖钱包 H5、小票充值）

用户要求：

1. 银通物联只有二维码支付网页版可用，删除网页版/小程序版分区和顶部银通扫码页；
2. 除二维码支付外，其他入口只保留“复制并打开微信粘贴”，复制 c1ns 短链，提示
   “直接打开搜索页面，搜索即可进入”；
3. 删除胖乖网页版“钱包 / 充值”（打开无用）；
4. 尝试增加胖乖“小票充值”。

改动：

- 银通物联移除「网页版 / 微信小程序」切换和「银通扫码页」卡片。
- 二维码支付保留官方网页版入口，并保留复制 `https://s.c1ns.cn/LLlzL` 的兜底。
- 一卡通充值、电费缴纳、洗澡扫码只保留「复制并开微信」：
  - 充值 `https://s.c1ns.cn/unHQ3`
  - 电费 `https://s.c1ns.cn/lZBrd`
  - 洗澡 `https://s.c1ns.cn/VxFlt`
  - 点击后复制短链并打开微信，提示“已复制链接并打开微信；直接打开搜索页面，搜索即可进入”。
- 删除 `PangguaiWalletWebActivity`、清单入口和“钱包 / 充值”按钮。
- 新增「小票充值」：
  - 从最近饮水设备详情的 `shopId` 取官方商户号；
  - 打开胖乖官方支付宝小程序 `user/recharge/buyGold/buyGold` 页面；
  - 读不到商户号时只打开官方小程序首页；
  - 不写死江西水利的商户号，不接触支付密码。
- 版本 `versionCode=27 / versionName=0.9.0`；测试总数 50，新增 1 项小票充值链接回归。

验证：

- `testDebugUnitTest`：**50 项全部通过**；归档
  `docs/evidence/unit-tests-v0.9.0/`、`tests-summary-v0.9.0.txt`。
- `assembleRelease` 成功；`apksigner` v2 校验通过；`aapt2 dump badging` 确认
  `versionCode=27 / versionName=0.9.0`、`application-label='合肥职业技术学院助手'`；
  APK 62,014,453 字节，SHA256
  `9f468e5d6c6eb9b7cbd2d30ff24d67ae3bfc0f448ec177a9a0879925665dcdf3`。
  证据：`docs/evidence/build-release-v0.9.0.log`、`apk-verify-v0.9.0.txt`、
  `apk-badging-v0.9.0.txt`、`apk-sha256-v0.9.0.txt`。
- **未验证（需真机/真实账号）**：小票充值能否从饮水设备详情读到 `shopId` 并通过
  支付宝小程序打开正确商户；二维码支付网页版是否稳定；c1ns 短链复制后在微信搜索
  页面的实际进入方式。

交付（0.9.0）：

- APK：`dist/hezhi-assistant-0.9.0.apk`；
- 源码包：`dist/hezhi-assistant-0.9.0-source.zip`；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学院助手-0.9.0/`。

## V0.8.2 记录（银通小程序明文 URL Scheme）

用户重新给出有效短链（大小写修正版）：

- 电费缴纳 `s.c1ns.cn/lZBrd` → 落地页 `path=pages/life/lifePay/selPayType/selPayType?type=2`
- 二维码付款 `s.c1ns.cn/LLlzL` → `path=pages/qrcode/qrcode?name=undefined`
- 一卡通充值 `s.c1ns.cn/unHQ3` → `path=pages/life/inAccount/index`
- 洗澡扫码 `s.c1ns.cn/VxFlt` → `path=pages/life/bluetooth/bluetooth`
- 一卡通首页 `s.c1ns.cn/B3zyT` 当前也返回 `pages/qrcode/qrcode?name=undefined`；
- 所有落地页 `wx-open-launch-weapp` 的 AppID 都是 `wxb6971b2438919f1e`。

改动：

- `WeChatMiniProgramPages` 增加 AppID、nativePath/nativeQuery 和
  `plainScheme()`：`weixin://dl/business/?appid=...&path=...&query=...&env_version=release`。
- 四个「微信小程序」入口改用这些明文 Scheme；「洗澡扫码」按用户最新叫法改名。
- 银通扫码页卡片和二维码付款都指向 `pages/qrcode/qrcode?name=undefined`。
- 默认页面切到「微信小程序」；网页版保留供用户查看，可手动切换。
- 版本 `versionCode=26 / versionName=0.8.2`；测试总数仍为 49。

验证：

- `testDebugUnitTest`：**49 项全部通过**；归档
  `docs/evidence/unit-tests-v0.8.2/`、`tests-summary-v0.8.2.txt`。
- `assembleRelease` 成功；`apksigner` v2 校验通过；`aapt2 dump badging` 确认
  `versionCode=26 / versionName=0.8.2`、`application-label='合肥职业技术学院助手'`；
  APK 62,014,481 字节，SHA256
  `b6b19becd1334cd9265617ba9502946fa958ab2362eb5e20106c3d1fb3bcb845`。
  证据：`docs/evidence/build-release-v0.8.2.log`、`apk-verify-v0.8.2.txt`、
  `apk-badging-v0.8.2.txt`、`apk-sha256-v0.8.2.txt`。
- **未验证（需真机）**：微信是否允许该小程序的明文 URL Scheme。若微信提示未开启
  “明文Scheme拉起此小程序”，需要小程序管理员在后台开启，或生成正式
  URL Scheme/URL Link；当前仍保留“复制并开微信”兜底。

交付（0.8.2）：

- APK：`dist/hezhi-assistant-0.8.2.apk`；
- 源码包：`dist/hezhi-assistant-0.8.2-source.zip`；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学院助手-0.8.2/`。

## V0.8.1 记录（银通扫码页入口）

用户确认：

- `#小程序://银通物联CARD/BqwJJmV5xusse4o` 是扫码页；
- `pages/logs/logs` 是小程序首页；
- 其他入口暂时保留，不删除，等用户看过再决定；
- 本次只验证/增加扫码页入口。

改动：

- 银通物联子页顶部新增固定卡片「银通扫码页」：
  - 「打开扫码页」：尝试 `weixin://dl/business/?t=BqwJJmV5xusse4o` 唤起微信；
    无微信处理时复制 `#小程序://银通物联CARD/BqwJJmV5xusse4o` 并打开微信；
  - 「复制并开微信」：直接复制该分享链接并打开微信。
- 原有四个入口、网页版/微信小程序切换和其他模块暂时保留。
- 版本 `versionCode=25 / versionName=0.8.1`；测试总数仍为 49。

验证：

- `testDebugUnitTest`：**49 项全部通过**；归档
  `docs/evidence/unit-tests-v0.8.1/`、`tests-summary-v0.8.1.txt`。
- `assembleRelease` 成功；`apksigner` v2 校验通过；`aapt2 dump badging` 确认
  `versionCode=25 / versionName=0.8.1`、`application-label='合肥职业技术学院助手'`；
  APK 62,014,481 字节，SHA256
  `48f57d283fbcf57b37306e606fcfe7e7d72650df2909e13c52423773cf4a8f2a`。
  证据：`docs/evidence/build-release-v0.8.1.log`、`apk-verify-v0.8.1.txt`、
  `apk-badging-v0.8.1.txt`、`apk-sha256-v0.8.1.txt`。
- **未验证（需真机）**：`weixin://dl/business/?t=<分享链接token>` 能否让微信直接
  进入扫码页；如果微信提示无法访问，只能使用「复制并开微信」后粘贴打开，或由小程序
  管理员生成真正的 URL Scheme/URL Link。

交付（0.8.1）：

- APK：`dist/hezhi-assistant-0.8.1.apk`；
- 源码包：`dist/hezhi-assistant-0.8.1-source.zip`；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学院助手-0.8.1/`。

## V0.8.0 记录（原生洗衣机 + 用户选项确认）

用户补充要求：

1. 洗衣机改用原生流程，参考 `233576/pangguai-ios`：扫码、选套餐、下单、余额/支付宝/
   微信支付、撤销订单；
2. 淋浴不需要；
3. 胖乖钱包/首页 H5 先保留，后续修；
4. 洗衣机支付“两种都做”，扫码用“系统相机拍照后本地识别”；
5. 银通物联四个网页按钮都不可用，需要“只留扫码入口”；但提供的
   `pages/qrcode/qrcode?name=undefined` / `pages/logs/logs` 只是小程序页面路径，不是
   外部可打开的完整链接，新增入口所对应的页面/链接仍需用户确认。

本版改动：

- 新增 `PangguaiLaundryActivity` + `PangguaiLaundryViewModel`：
  - 系统相机拍照 + 本地 ZXing 解码二维码；也支持手动机器码/粘贴官方二维码链接；
  - 最近洗衣机列表（categoryCode=wash）；设备详情、异常/公告、套餐选择；
  - `/trade/create` 下单、`/pay/ticket/getAvailablePayTypeList` 查询渠道；
  - 支付方式：余额 `/pay/unify/pay` 直接扣；支付宝/微信 `/pay/unify/prePay`
    生成二维码，并尝试直接拉起对应 App；微信 31/32 双向重试；
  - 手动“我已支付”查 `/order/pay_status`；撤销 `/order/cancel`；
  - 2128（上一笔未支付）提示先撤销。
- 服务端账单弹层对状态 0（待支付）增加撤销按钮和确认框。
- 保持 H5 钱包/首页入口（按用户要求后续修）；银通物联模块本版先未改动，等待确认扫码
  入口的完整链接或对应分享链接。
- 版本 `versionCode=24 / versionName=0.8.0`；测试总数 49，新增 2 项洗衣机扫码/支付串
  解析回归。

验证：

- `testDebugUnitTest`：**49 项全部通过**；归档
  `docs/evidence/unit-tests-v0.8.0/`、`tests-summary-v0.8.0.txt`。
- `assembleRelease` 成功；`apksigner` v2 校验通过；`aapt2 dump badging` 确认
  `versionCode=24 / versionName=0.8.0`、`application-label='合肥职业技术学院助手'`；
  APK 62,014,481 字节，SHA256
  `e0695f293ed70f25cad1dfc800a552e4693fed34c3ff0b1edc999cbe8a6ce46e`。
  证据：`docs/evidence/build-release-v0.8.0.log`、`apk-verify-v0.8.0.txt`、
  `apk-badging-v0.8.0.txt`、`apk-sha256-v0.8.0.txt`。
- **未验证（需真机/真实账号）**：系统相机拍照二维码识别、洗衣机下单、余额/支付宝/
  微信支付、支付状态、撤销；`2026` 等接口返回字段和风控可能不同。

交付（0.8.0）：

- APK：`dist/hezhi-assistant-0.8.0.apk`；
- 源码包：`dist/hezhi-assistant-0.8.0-source.zip`；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学院助手-0.8.0/`。

## V0.7.2 记录（参考 JUWP 补齐胖乖开水功能）

用户指出 JUWP 项目已有现成的胖乖实现，并提供两个补充条件：洗衣机参考
pangguai-ios，淋浴不需要，充值商户号“先用官方的”。

本版改动（这是胖乖水功能批次，洗衣机原生流程尚未在本版接入）：

- 参考 JUWPHub 的 `data/qiekj`（GPL-3.0，仅协议与流程参考，代码按本仓库 MIT 风格
  用 Kotlin/OkHttp 重写）：
  - `order/sync`：`afterPay/creating` 后确认后付订单；
  - `order/list` + `order/detail`：服务端账单与详情；
  - `goods/endWater` + `supportAppUserFinish`：出水中「结束用水」，机型不支持时引导
    在设备端按结束并继续等待；
  - 轮询以 `status==5` 为结束，`workStatus==2` 只判是否出水，空 data 不提前结算；
  - 积分抵扣开关（两套 promotions）；
  - 系统通知：结算成功/失败或超时提醒，Android 13+ 请求通知权限。
- 钱包与充值：新增 `PangguaiWalletWebActivity`，将当前 token 注入
  `h5.qiekj.com` 的 localStorage 与 AppToken cookie，打开官方「钱包 / 充值」H5；
  不写死任何学校商户号（JUWP 的江西水利 shopId 未使用）。
- 仍未做：胖乖洗衣机原生流程（参考 pangguai-ios 的下一批）、淋浴（用户明确不需要）。
  JUWP 明确说明胖乖服务端没有添加/绑定新设施接口，所以“扫码添加设备”按现有协议
  不实现。
- 版本 `versionCode=23 / versionName=0.7.2`；测试总数 47，新增 2 项水流程规则回归。

验证：

- `testDebugUnitTest`：**47 项全部通过**；归档
  `docs/evidence/unit-tests-v0.7.2/`、`tests-summary-v0.7.2.txt`。
- `assembleRelease` 成功；`apksigner` v2 校验通过；`aapt2 dump badging` 确认
  `versionCode=23 / versionName=0.7.2`、`application-label='合肥职业技术学院助手'`；
  APK 61,965,261 字节，SHA256
  `e3ac25b461a8631652c5d63b69e8d09df7fe0ddf68c5baadfd30f302faaa19d7`。
  证据：`docs/evidence/build-release-v0.7.2.log`、`apk-verify-v0.7.2.txt`、
  `apk-badging-v0.7.2.txt`、`apk-sha256-v0.7.2.txt`。
- **未验证（需真机/真实账号）**：服务端账单、`order/sync`、远程结束、通知权限与通知；
  官方 H5 的钱包/充值在普通 WebView 里的 token 注入和页面表现。

交付（0.7.2）：

- APK：`dist/hezhi-assistant-0.7.2.apk`；
- 源码包：`dist/hezhi-assistant-0.7.2-source.zip`；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学院助手-0.7.2/`。

## V0.7.1 记录（银通物联改接官方网页版）

用户选择方案 1：不再依赖微信跳转，改用 App 内打开银通物联官方网页版。

技术依据：

- 用户抓到的 `api.etslink.net` 是后台 API，`report-online.sh.wxgateway.com` 是微信
  网关 SDK 上报，不是小程序入口。
- 其官方 H5 为 `https://etslinkh5.etslink.net`，前端通过
  `https://api.etslink.net/api` 访问后端；公开前端脚本显示路由
  `/User_login`、`/Recharge`、`/Myqrcode`、`/selPayType`、`/Index`。
- 学校列表 API 查到「合肥职业技术学院」的 `school_no=220725034875`。

改动：

- 生活页「银通物联」新增「网页版 / 微信小程序」切换，默认网页版。
- 四个按钮的网页版目标：
  - 一卡通充值：`/Recharge`
  - 二维码付款：`/Myqrcode`
  - 电费缴纳：`/selPayType?type=2`
  - 扫码用水：登录后进入官方 `/Index`，由用户点击页面内「扫码用水」入口；
    H5 会尝试调起微信小程序。
- 新增 `CampusCardWebActivity`，内置 WebView 打开官方 H5，先到登录页
  `User_login?school_no=220725034875`，登录成功后自动跳目标页面。
  - 不伪造微信 UA，不保存一卡通密码。
  - http/https 正常跳转；外部协议（如 `weixin://`、`alipays://`）交给系统处理。
  - 支持返回上一页、刷新、在浏览器打开；记录加载/错误诊断事件。
- 保留原微信小程序入口，用户可切回。
- 版本 `versionCode=22 / versionName=0.7.1`。

验证：

- `testDebugUnitTest`：**45 项全部通过**；新增网页版路径和登录 URL 断言。
- `assembleRelease` 成功；`apksigner` v2 校验通过；`aapt2 dump badging` 确认
  `versionCode=22 / versionName=0.7.1`、`application-label='合肥职业技术学院助手'`；
  APK 61,948,177 字节，SHA256
  `4ca949afaaffef71741c21043b682c005bda7ee12c210778382a983e668f9f6f`。
  证据：`docs/evidence/build-release-v0.7.1.log`、`apk-verify-v0.7.1.txt`、
  `apk-badging-v0.7.1.txt`、`apk-sha256-v0.7.1.txt`。
- **未验证（需真机）**：官方 H5 在普通 Android WebView 中的登录（学号/密码/验证码）、
  充值、付款码、电费页面；扫码用水由 H5 调起微信小程序是否成功；外部支付跳转是否正常。

交付（0.7.1）：

- APK：`dist/hezhi-assistant-0.7.1.apk`；
- 源码包：`dist/hezhi-assistant-0.7.1-source.zip`；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学院助手-0.7.1/`。

## V0.7.0 记录（银通物联微信小程序快捷入口）

用户提供四个微信小程序分享链接（均为 `#小程序://银通物联CARD/<token>`）：

- 充值：`mE1FMorv2L0TiAk`
- 二维码付款：`BqwJJmV5xusse4o`
- 电费缴纳：`kk0wpmhI9IloRFy`
- 扫码用水：`pUAg9Q6TQzUMuyk`

技术判断：

- `#小程序://` 是微信客户端内部协议，外部 Android App 不能直接识别；要稳定一键打开，
  需要小程序管理员提供 URL Scheme（`weixin://dl/business/?t=...`）、URL Link
  （`https://wxaurl.cn/...`）或 appid+页面路径（明文 URL Scheme）。
- 把四个 token 直接拼成 `https://wxaurl.cn/<token>` 实测返回
  `support.weixin.qq.com/deeplink/noaccess`（RetKey 14），不能作为 URL Link 使用。
- 公开信息只能查到小程序主体和脱敏 AppID，无法拼出完整的明文 scheme。

改动：

- 生活页新增第三个子页「银通物联」，四个入口卡片：一卡通充值、二维码付款、电费缴纳、
  扫码用水；每个卡片提供「打开小程序」和「复制并开微信」。
- 打开逻辑先尝试 `weixin://dl/business/?t=<token>`（指定微信包名）；失败时复制
  `#小程序://银通物联CARD/<token>` 并打开微信，提示用户粘贴到聊天/文件传输助手后点击。
- 这在界面上明确标注：外部 App 不能保证 `#小程序://` 一键直达，复制是兜底。
- 版本 `versionCode=21 / versionName=0.7.0`。

验证：

- `testDebugUnitTest`：**45 项全部通过**；新增四入口名称/token 与 scheme/分享链接格式回归。
  归档：`docs/evidence/unit-tests-v0.7.0/`、`tests-summary-v0.7.0.txt`。
- `assembleRelease` 成功；`apksigner` v2 校验通过；`aapt2 dump badging` 确认
  `versionCode=21 / versionName=0.7.0`、`application-label='合肥职业技术学院助手'`；
  APK 61,931,753 字节，SHA256
  `a99df79cafe70db7042512980c3c713b223ecf7bdfca3f47d745dc56f6e7105b`。
  证据：`docs/evidence/build-release-v0.7.0.log`、`apk-verify-v0.7.0.txt`、
  `apk-badging-v0.7.0.txt`、`apk-sha256-v0.7.0.txt`。
- **未验证（需真机）**：`weixin://dl/business/?t=<短链token>` 是否能被微信解析为对应
  页面；若不能，需要使用复制链接兜底，或补充正式的 URL Scheme/URL Link。

交付（0.7.0）：

- APK：`dist/hezhi-assistant-0.7.0.apk`；
- 源码包：`dist/hezhi-assistant-0.7.0-source.zip`；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学院助手-0.7.0/`。

## V0.6.6 记录（学习通签到消息不触发）

用户反馈：学习通签到消息不会触发（不出现为待办）。

原因与改动：

- 0.6.2 为减少重复通知引入了 `!notice.isRead` 过滤。签到通知在服务端通常已经被标记为
  已读（尤其推送/看过之后），因此会被提前过滤，导致签到任务不出现。
- 取消服务端 `isread` 过滤；通知仍按关键词（签到/作业/考试/测验/截止/提交/问卷/讨论）
  和 14 天时间窗进入候选，是否隐藏完全由用户手动「标记已读」决定。
- 增加通知同步诊断事件：`通知中心 N 条，关键词候选 M 条，签到 K 条`，方便下一次报告确认
  签到消息是否由服务端下发。
- 版本 `versionCode=20 / versionName=0.6.6`。

验证：

- `testDebugUnitTest`：**44 项全部通过**；归档
  `docs/evidence/unit-tests-v0.6.6/`、`tests-summary-v0.6.6.txt`。
- `assembleRelease` 成功；`apksigner` v2 校验通过；`aapt2 dump badging` 确认
  `versionCode=20 / versionName=0.6.6`、`application-label='合肥职业技术学院助手'`；
  APK 61,931,753 字节，SHA256
  `a7d6577a6365a4b7c81249b0c59d6ef7e52fb4639a623186db509f856980d06b`。
  证据：`docs/evidence/build-release-v0.6.6.log`、`apk-verify-v0.6.6.txt`、
  `apk-badging-v0.6.6.txt`、`apk-sha256-v0.6.6.txt`。
- **未验证（需真机/真实账号）**：签到通知在取消 isread 过滤后是否出现在“签到”分类；
  若仍不出现，需要看诊断事件中“签到 K 条”是否为 0，以区分服务端未下发与本地筛选问题。

交付（0.6.6）：

- APK：`dist/hezhi-assistant-0.6.6.apk`；
- 源码包：`dist/hezhi-assistant-0.6.6-source.zip`；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学院助手-0.6.6/`。

## V0.6.5 记录（更换校徽图标 + 应用改名 + 去水印）

用户要求：

1. 应用图标换成提供的合肥职业技术学院校徽；
2. 图标周围为白底；
3. 去掉校徽图片右下角水印；
4. 软件名改为“合肥职业技术学院助手”。

改动：

- 用校徽原图裁剪出外圈蓝色徽章（中心约 616,655、半径 590），4x 超采样圆形蒙版去掉
  右下角水印和外部白边，保存无背景母版 `samples/school_logo.png`。
- `tools/make_icons.py` 改为从校徽母版生成：
  - 传统 `ic_launcher.png`：白底方形，校徽占 82%；
  - 传统 `ic_launcher_round.png`：白色圆底，校徽占 82%；
  - Android 8+ Adaptive Icon 前景：透明底校徽，占 108dp 画布的 58%（避让安全区）；
  - `colors.xml` 的 `ic_launcher_background` 从 `#111114` 改为 `#FFFFFF`。
- 应用名相关资源与界面校名统一：
  - `strings.xml` 的 `app_name/full_app_name` → “合肥职业技术学院助手”，`school_name` →
    “合肥职业技术学院”；
  - `SampleData.APP_NAME/SCHOOL`、标题页 eyebrow、教务中心/取件中心标题、
    演示资料、自检报告标题同步更新。
- 版本 `versionCode=19 / versionName=0.6.5`。

验证：

- `testDebugUnitTest`：**44 项全部通过**；归档
  `docs/evidence/unit-tests-v0.6.5/`、`tests-summary-v0.6.5.txt`。
- `assembleRelease` 成功；`apksigner` v2 校验通过；`aapt2 dump badging` 确认
  `versionCode=19 / versionName=0.6.5`，`application-label='合肥职业技术学院助手'`；
  APK 61,931,749 字节，SHA256
  `c5df96f3ea61b1a2555f2550ac9c2584a8f2238ed7c94c821091ffe3c12a0fc4`。
  证据：`docs/evidence/build-release-v0.6.5.log`、`apk-verify-v0.6.5.txt`、
  `apk-badging-v0.6.5.txt`、`apk-sha256-v0.6.5.txt`。
- 已通过图片查看确认生成的 `ic_launcher.png` 无水印、白底。
- **未验证（需真机）**：OnePlus 桌面上的 Adaptive Icon 实际遮罩/白底效果；覆盖安装后
  桌面图标和名称可能需要重启桌面或重新安装才会刷新。

交付（0.6.5）：

- APK：`dist/hezhi-assistant-0.6.5.apk`；
- 源码包：`dist/hezhi-assistant-0.6.5-source.zip`；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学院助手-0.6.5/`。

## V0.6.4 记录（更新快递账号引导文案）

用户要求：把“请先在「我的→快递账号」登录顺丰/淘宝/拼多多/如意邻里”改为从
「身份码取件」进入「快递账号」的路径。

改动：

- 将 App 内所有“我的 → 快递账号”用户可见文案统一改为“身份码取件 → 快递账号”：
  快递未登录/登录失效提示、搜索未登录提示、登录更多平台按钮、登录平台按钮及
  `PickupAccountScreen` 注释。
- 实际需要点击的路径是：`取件` Tab → `身份码取件` 按钮 → 快递平台中心的 `快递账号` Tab。
- 版本 `versionCode=18 / versionName=0.6.4`；测试总数仍为 44。

验证：

- `testDebugUnitTest`：**44 项全部通过**；归档
  `docs/evidence/unit-tests-v0.6.4/`、`tests-summary-v0.6.4.txt`。
- `assembleRelease` 成功；`apksigner` v2 校验通过；`aapt2 dump badging` 确认
  `versionCode=18 / versionName=0.6.4`；APK 61,590,445 字节，SHA256
  `9f10f444dc413d51591a8d56331b6d22bfb187f9e4074f482932a7e6f7811acd`。
  证据：`docs/evidence/build-release-v0.6.4.log`、`apk-verify-v0.6.4.txt`、
  `apk-badging-v0.6.4.txt`、`apk-sha256-v0.6.4.txt`。
- **未验证（需真机）**：文案在窄屏卡片/按钮中的换行显示。

交付（0.6.4）：

- APK：`dist/hezhi-assistant-0.6.4.apk`；
- 源码包：`dist/hezhi-assistant-0.6.4-source.zip`；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学校助手-0.6.4/`。

## V0.6.3 记录（通知已读改为用户自行选择）

用户要求：不要自动标记已读，改为自己选择。

改动：

1. `LearningScreen.launchTask` 不再在打开通知时调用 `markNoticeTaskRead`；点「去处理」
   返回后通知仍留在列表，用户确认看完/处理完后再点卡片上的 **「标记已读」**。
2. 通知类任务卡片新增「标记已读」文字按钮；点击后调用原有本地已读逻辑，立即从列表过滤
   并写入本机已读集合（最多 300 条，退出学习通清空）。作业/考试卡片不出现此按钮。
3. 服务端 `isread=1` 的通知仍不作为待办显示；本地手动标记不修改服务端。
4. 版本 `versionCode=17 / versionName=0.6.3`。

验证：

- `testDebugUnitTest`：**44 项全部通过**；归档
  `docs/evidence/unit-tests-v0.6.3/`、`tests-summary-v0.6.3.txt`。
- `assembleRelease` 成功；`apksigner` v2 校验通过；`aapt2 dump badging` 确认
  `versionCode=17 / versionName=0.6.3`；APK 61,590,445 字节，SHA256
  `a047567ccf7a8ae1dfce59a156272b9f1ef486f1b637e6317634bcf609dd9048`。
  证据：`docs/evidence/build-release-v0.6.3.log`、`apk-verify-v0.6.3.txt`、
  `apk-badging-v0.6.3.txt`、`apk-sha256-v0.6.3.txt`。
- **未验证（需真机）**：卡片上「标记已读」按钮的布局（窄屏下与「去处理」是否拥挤）和
  点击后立即消失的交互。

交付（0.6.3）：

- APK：`dist/hezhi-assistant-0.6.3.apk`；
- 源码包：`dist/hezhi-assistant-0.6.3-source.zip`；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学校助手-0.6.3/`。

## V0.6.2 记录（通知任务点击即本地已读）

用户反馈 0.6.1 诊断报告：

- 应用 0.6.1 / versionCode=15，网络探测全部 HTTP 200；
- 最近事件显示 07:42～07:48 多次打开通知任务，均成功进入
  `/mooc-ans/mooc2/work/view`（作业详情）与 `/exam-ans/exam/test/look`，说明 0.6.0
  的直达链接修复生效；
- 但通知卡片在返回后仍以“待查看”出现，说明 0.6.1 的返回回调标记在真机流程中未生效。

改动：

1. 取消“WebView 返回回调里标记”的方案；改为在课程待办卡片点击通知任务时，若 ID 以
   `notice-` 开头，立即写入本地已读集合并马上过滤当前列表。不依赖 ActivityResult 回调
   或 Activity 是否重建。
2. 通知任务命中服务端 `isread` 为已读时不再生成待办；`isread` 缺失时默认按未读处理
   （与社区实现一致）。
3. 诊断事件加入任务 ID 和“本地标记通知已读 id=…”记录，方便下一轮验证；版本行继续使用
   `versionCode`。
4. 版本 `versionCode=16 / versionName=0.6.2`。

验证：

- `testDebugUnitTest`：**44 项全部通过**；归档
  `docs/evidence/unit-tests-v0.6.2/`、`tests-summary-v0.6.2.txt`。
- `assembleRelease` 成功；`apksigner` v2 校验通过；`aapt2 dump badging` 确认
  `versionCode=16 / versionName=0.6.2`；APK 61,590,445 字节，SHA256
  `d891fe478401081092ccf04234d2f9f475a0ddc7f43a6c5d6b8683e4d6b14468`。
  证据：`docs/evidence/build-release-v0.6.2.log`、`apk-verify-v0.6.2.txt`、
  `apk-badging-v0.6.2.txt`、`apk-sha256-v0.6.2.txt`。
- **未验证（需真机）**：点击通知后列表立即消失；如果用户只点开未完成，通知也会本地
  隐藏。需用户安装 0.6.2 后复测。

交付（0.6.2）：

- APK：`dist/hezhi-assistant-0.6.2.apk`；
- 源码包：`dist/hezhi-assistant-0.6.2-source.zip`；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学校助手-0.6.2/`。

## V0.6.1 记录（通知去处理后返回仍显示待办）

用户反馈：在 0.6.0 点开学习通待办并返回后，卡片仍显示为待办。

原因与改动：

- 用户点开的卡片来自通知中心（类型“通知”，状态“待查看”），没有课程作业/考试那样的
  服务端“已完成”状态；0.6.0 每次刷新都会把同一批未读通知重新构造为待办。
- `MainViewModel` 新增本地通知已读集合（`learning_read_notice_tasks`，最多 300 条）：
  `LearningScreen` 打开 `notice-` 前缀的任务并返回后调用 `markNoticeTaskRead`，立即过滤
  当前列表并持久化；后续 `refreshTodos` / 登录同步同样过滤。作业/考试任务不受影响；
  退出学习通时清空已读集合。
- 新增纯函数 `filterLocalReadNotices(tasks, readIds)` 与回归测试。
- 修复 0.6.0 一键诊断版本行把 versionCode 误标为 `versionName` 的问题。
- 版本 `versionCode=15 / versionName=0.6.1`。

验证：

- `testDebugUnitTest`：**44 项全部通过**；归档
  `docs/evidence/unit-tests-v0.6.1/`、`tests-summary-v0.6.1.txt`。
- `assembleRelease` 成功；`apksigner` v2 校验通过；`aapt2 dump badging` 确认
  `versionCode=15 / versionName=0.6.1`；APK 61,590,445 字节，SHA256
  `cd0cf037f01ad33537e3f9fd64760d90025e8cb4c91b8040241369eb1cd06609`。
  证据：`docs/evidence/build-release-v0.6.1.log`、`apk-verify-v0.6.1.txt`、
  `apk-badging-v0.6.1.txt`、`apk-sha256-v0.6.1.txt`。
- **未验证（需真机）**：通知卡片打开并返回后确实立即消失；如果用户只打开未完成，
  通知也会本地隐藏（课程作业列表/考试列表仍按服务端状态保留），需确认这一交互符合
  使用习惯。

交付（0.6.1）：

- APK：`dist/hezhi-assistant-0.6.1.apk`；
- 源码包：`dist/hezhi-assistant-0.6.1-source.zip`；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学校助手-0.6.1/`。

## V0.6.0 记录（学习通通知直达 + 一键诊断）

用户反馈与建议：

1. 学习通待办中点击「去处理」打开页面白屏（截图显示进入的是
   `notice.chaoxing.com/pc/notice/myNotice` 通知中心，列表空白）；
2. 建议在软件里加入一键诊断，方便定位和修复问题。

原因与改动：

1. 通知接口的 `attachment` 字段里带有作业/考试直达链接
   （`att_web.url`，形如 `https://mooc1-api.chaoxing.com/examApi/intoexamorwork?...`），
   0.5.x 的解析器只保留了标题/正文，导致通知类待办统一开了通知中心。
2. `ChaoxingParsers` 新增 `attachmentName/attachmentUrl` 解析：兼容 JSON 数组/对象、
   `att_web`、HTML 实体和相对路径；`ChaoxingApi` 的 `actionUrl` 优先使用附件 URL，
   无附件才回退通知中心；详情中显示附件名。
3. 学习通网页加载失败/HTTP 错误/页面完成（去掉 query 的 URL）写入脱敏诊断事件；
   学习通错误、胖乖/云运动错误也会记录最近事件。
4. 新增 `diagnostics/`：
   - 应用 versionName/versionCode、设备型号、Android 版本、WebView 提供方；
   - 学习通 Cookie 数/登录 Cookie、教务/胖乖/云运动登录态（只显示是否登录和脱敏账号）、
     快递平台凭据数量；
   - 并行 GET 探测：百度基线、i.chaoxing、notice.chaoxing、mooc1-api、
     userapi.qiekj、sports.aiyyd:8000；
   - 最近 40 条脱敏事件与排查建议；
   - 报告不含 token/密码/验证码/Cookie 值，URL 去掉 query；支持复制和导出
     `Download/DSH-Go/hezhi-diagnostics-<时间戳>.txt`。
5. 「关于」页新增「一键诊断」卡片与按钮；`MainViewModel` 新增 `runDiagnostics()`。
6. 版本 `versionCode=14 / versionName=0.6.0`。

验证：

- `testDebugUnitTest`：**43 项全部通过**；新增通知附件 URL 解析、诊断 URL 清理、
  敏感字段脱敏回归。归档：`docs/evidence/unit-tests-v0.6.0/`、
  `tests-summary-v0.6.0.txt`。
- `assembleRelease` 成功；`apksigner` v2 校验通过；`aapt2 dump badging` 确认
  `versionCode=14 / versionName=0.6.0`；APK 61,574,061 字节，SHA256
  `b5ac108ea8046af5723c546fd89ab3dffd8b14b5f3b4144cc3278d363a232148`。
  证据：`docs/evidence/build-release-v0.6.0.log`、`apk-verify-v0.6.0.txt`、
  `apk-badging-v0.6.0.txt`、`apk-sha256-v0.6.0.txt`。
- **未验证（需真机）**：真实作业/考试通知附件链接在 WebView 中是否能直达作答页；
  无附件通知回退通知中心是否仍空白；一键诊断在真机上的网络探测结果、复制/导出交互。
  这些在本工作副本中没有真实账号/真机操作通道，需安装后验证。

交付（0.6.0）：

- APK：`dist/hezhi-assistant-0.6.0.apk`；
- 源码包：`dist/hezhi-assistant-0.6.0-source.zip`；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学校助手-0.6.0/`。

## V0.5.1 记录（修复胖乖生活获取验证码显示未登录）

用户反馈：在「生活 → 胖乖生活」输入手机号点击获取验证码，服务端提示「未登录」。

原因与修复：

- 0.5.0 的 `sendCode` 请求 `/user/smsCode`。该接口在当前服务端返回
  `code=2 / msg=未登录`；社区 1.151.x 维护者可能在旧版本上验证过该路径，但当前
  未登录发码应走 H5/社区客户端使用的公开接口。
- 改为 `POST /common/sms/sendCode`，表单 `phone` + `template=reg`，不携带 token；
  请求头仍带 `Version=1.151.1`、`channel=android_app`、毫秒时间戳与 SHA-256 `sign`。
  登录继续使用 `POST /user/reg`（`channel=android_app` + `phone` + `verify`）。
- `versionCode=12 / versionName=0.5.1`。

验证：

- `testDebugUnitTest`：**40 项全部通过**；归档
  `docs/evidence/unit-tests-v0.5.1/`、`tests-summary-v0.5.1.txt`。
- `assembleRelease` 成功；`apksigner` v2 校验通过；`aapt2 dump badging` 确认
  `versionCode=12 / versionName=0.5.1`；APK 61,557,677 字节，SHA256
  `4b8460347f89ff1d3937f466a1636f380b4edd852e97585a6076c7dca0260494`。
  证据：`docs/evidence/build-release-v0.5.1.log`、`apk-verify-v0.5.1.txt`、
  `apk-badging-v0.5.1.txt`、`apk-sha256-v0.5.1.txt`。
- **未验证**：真实胖乖账号的验证码短信、`/user/reg` 登录和后续余额/设备流程。此次只
  修复了发码端点；如果登录仍失败，需要根据服务端返回的具体 code/msg 再判断。

交付（0.5.1）：

- APK：`dist/hezhi-assistant-0.5.1.apk`；
- 源码包：`dist/hezhi-assistant-0.5.1-source.zip`；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学校助手-0.5.1/`。

## V0.5.0 记录（胖乖生活、云运动只读、移除抖音登录与手动身份码）

用户需求：

1. 在现有合职助手中接入胖乖生活，能在 App 内登录、查看并使用其设备能力；
2. 抖音网页登录已不可用，移除抖音商城验证入口；
3. 增加云运动读取功能：查看跑步次数、目标和成绩；
4. 「身份码取件」改为直接进入平台中心第二个页面（实时身份码页）；删除最初本地手动
   添加身份码的空壳功能；
5. 运单号查询后，由用户选择是否添加快递。

代码改动：

1. 删除 `Platform.DOUYIN`、`DouyinAdapter`、`DouyinLoginActivity`、账号页登录分支和
   清单 Activity；旧本地抖音凭据不再恢复。
2. 删除底部「身份码」Tab、`IdentityScreen`、运行期手动身份码模型/存储/条码生成器及
   自检示例；`PickupScreen` 的「身份码取件」改为打开
   `PickupCenterActivity.TAB_IDENTITY`（快递平台中心第二个 Tab）。
3. `ExpressViewModel` 新增 `searchCandidate`，查询（含手机尾号验证）只展示结果，不自动
   `addTracked`；查询区新增「添加快递 / 暂不添加」，只有点「添加快递」才加入列表并持久化。
4. 新增 `life/pangguai/`：`/user/smsCode` 发码、`/user/reg` 登录、`/user/userHome`、
   `/user/balance`、`/goods/latestUsed?categoryCode=5`；设备启动按 SKU → 详情 →
   风险/后付渠道/位置预检 → `/goods/water/unlock` → `/goods/water/sync` →
   `/order/afterPay/creating` → `/order/detail`；请求头签名按当前协议 SHA-256。
5. 新增 `life/yunsport/`：学校 `schoolId=122`、服务基址
   `https://sports.aiyyd.com:8000/`；只读登录与
   `/run/getHomeRunInfo`、`/run/listXnYearXqByStudentId`、
   `/run/crsReocordInfoList`、`/run/myInfoCrsRunInfo`、`/score/list`；Kotlin 实现
   SM4-ECB/PKCS7、Base64 信封、MD5 签名和响应解码。
6. 新增「生活」Tab（`LifeScreen`）与两个子页；底部 Tab 恢复为四个：课程表、学习、取件、
   生活。
7. tokens/学号/本机设备标识只保存到 Android Keystore 加密存储；两模块均不保存密码、
   短信验证码。

验证：

- `testDebugUnitTest`：**40 项全部通过**，含新增 7 项胖乖签名、云运动签名/SM4 参考向量、
  gzip 响应解码与目标/记录/汇总字段解析。归档：
  `docs/evidence/unit-tests-v0.5.0/`、`tests-summary-v0.5.0.txt`。
- `assembleRelease` 成功；`apksigner` v2 校验通过；`aapt2 dump badging` 确认
  `versionCode=11 / versionName=0.5.0`；APK 61,557,677 字节，SHA256
  `7bb577fda322d2a052993af213c347642c311e90cb82743d2e8e07271624ea5b`。
  证据：`docs/evidence/build-release-v0.5.0.log`、`apk-verify-v0.5.0.txt`、
  `apk-badging-v0.5.0.txt`、`apk-sha256-v0.5.0.txt`。
- **未验证（需真机/真实账号）**：胖乖生活真实短信登录、余额/设备列表与一键启动的线上
  结果；云运动真实账号登录、目标/记录/成绩接口返回与页面渲染；Android 真机上的生活页
  布局与键盘/滚动。本工作副本没有这些账号，也没有可用的安装/真机操作通道。
- 当前胖乖生活只支持最近使用的饮水类设备（`categoryCode=5`）与后付启动流程；不支持
  扫码添加新设备、洗衣机/淋浴所需的交易与支付宝付款。云运动只读客户端没有任何
  start/split/finish 方法。

交付（0.5.0）：

- APK：`dist/hezhi-assistant-0.5.0.apk`；
- 源码包：`dist/hezhi-assistant-0.5.0-source.zip`；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学校助手-0.5.0/`。

## V0.4.2 记录（修正 WebVPN token + 专业管理系统页面读取）

用户反馈与证据：

1. 0.4.1 登录后白屏，随后出现 `net::ERR_CONNECTION_ABORTED`。
2. 用户给出学校官方入口：
   `https://hfzy.vpn.htc.edu.cn:10443/https/webvpn572a7565034aef8be495b150587afe12da814daa4ece43cdcce97b0975014de5/edu_major/stuMainPage.do`，
   其中 `webvpn` token 与 AES-CBC(`zygl.htc.edu.cn:9080`) 的计算结果完全一致。
3. 用户提供的浏览器截图显示当前系统是「专业管理系统」，页面路径
   `排课管理 > 课表 > 学生课表`；表格列为星期一至星期五，单元格按
   课程名 / 周次 / 全周 / 教室 / 教师 分行显示。

诊断：

- 0.4.0/0.4.1 的 `ACADEMIC_ENTRY` 用 `zygl.htc.edu.cn`（缺少 `:9080`）计算 token，
  得到 `485c…`；正确 token 是 `572a…`。错误 token 导致教务连接被中止。
- 学校实际系统不是参考项目的 `/jwglxt` 新版正方，而是 `/edu_major/*.do` 的
  「专业管理系统」。原 `kbcx/cjcx/kwgl/cdjy` 接口不适用。

代码改动：

1. `AcademicDefaults` 新增 `SERVICE_PORT=9080`、`SERVICE_AUTHORITY`，`ACADEMIC_ENTRY`
   改为带端口 token 的 `edu_major/stuMainPage.do`；`WebVpnUrls.proxyIfInternal`
   对带端口的内部地址使用 `host:port` 计算 token。
2. `AcademicWebActivity` 启动时检查保存的 base 是否包含新 token；旧会话标记清掉
   （保留 WebView Cookie）。登录后若检测到 `/edu_major` 且不含 `/jwglxt` 等正方标记，
   进入专业管理系统查看模式，不再自动请求正方接口。
3. 查看模式右上角新增「读取本页」：读取当前页（含同源 iframe）HTML，按专业管理系统
   表格解析课表，成功后走原有的课表替换逻辑。顶部提示引导用户进入
   「排课管理 > 课表 > 学生课表」。
4. 解析器增强：
   - 单元格课程名/教室在 HTML 里被拆成多行时重新拼接；
   - 过滤「全周/单周/双周」，教师取最后一个像人名的行，兼容教室在教师前后两种顺序；
   - 相邻节次重复出现的同一门课合并；
   - 页面无校历开学日期的场景，`TimetableScreen` 在同步结果无 termStart 时选到最早
     有课的一周，并在提示里提醒手动设置开学日期。
5. 读取本页会保存本地结构快照 `Download/DSH-Go/jiaowu-snapshot-*.json`；
   `AcademicDebug` 去掉 script/style、隐藏 input 和 URL 查询参数值，不联网。
6. 系统返回键优先在 WebView 历史里后退，无历史才关闭。
7. `versionCode=10 / versionName=0.4.2`，测试总数 33。
8. 登录页判定只把“可见的密码框 + 登录 URL/标题”当作通用登录信号，避免专业管理系统里
   隐藏的修改密码 `input[type=password]` 被误判为登录页。

验证：

- 未登录 curl 跟随正确 token 的 `stuMainPage.do`：自跳转 → `/enlink/sso/login` →
  学校统一认证 CAS 登录页（200）；token 与用户给出的官方 URL 一致。
- `testDebugUnitTest`：**33 项全部通过**；新增专业管理系统表格样例
  （课程名拆行、全周、教室拆行、相邻节次重复）回归。归档：
  `docs/evidence/unit-tests-v0.4.2/`、`tests-summary-v0.4.2.txt`。
- `assembleRelease` 成功；`apksigner` v2 校验通过；`aapt2 dump badging` 确认
  `versionCode=10 / versionName=0.4.2`；APK 58,559,427 字节，
  SHA256 `4a5980ebd8038251254f6a61a2c5a7da8707b1009fb510a9c2b3805c42709545`。
  证据：`docs/evidence/build-release-v0.4.2.log`、`apk-verify-v0.4.2.txt`、
  `apk-badging-v0.4.2.txt`、`apk-sha256-v0.4.2.txt`。
- 嵌入 JS 全部通过 `node --check`。
- **未验证（需真机）**：专业管理系统在 App WebView 中的实际渲染、从主页面进入课表页的
  点击路径、真实课表 HTML 的解析结果。解析器当前依据用户截图和合成表格回归；
  需要用户安装 0.4.2 后用本人账号进入课表页点「读取本页」，并保留生成的
  `jiaowu-snapshot-*.json` 以便按真实 HTML 调整。
- **未适配（已知缺口）**：教务中心的成绩/考试/调课/空教室仍按新版正方接口实现，
  对当前专业管理系统不工作；选择这些入口会打开官方页面并提示暂不支持。

交付（0.4.2）：

- APK：`dist/hezhi-assistant-0.4.2.apk`；
- 源码包：`dist/hezhi-assistant-0.4.2-source.zip`（最终构建后生成）；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学校助手-0.4.2/`。

## V0.4.1 记录（修复 CAS 登录页只显示 Logo）

需求：用户发来真机截图——教务 WebView 打开到学校 CAS 后，正文字段只显示
`统一身份认证平台` Logo 和大面积浅灰背景，没有用户名/密码/验证码登录框。

### 截图诊断

- 截图的正文背景是 `#ebebeb`，与 CAS 的 `body { background:#ebebeb }` 完全一致；
  白色 Logo 是移动端 `.mobile` 里的 `logo-login.png`（270×46），说明 `login.css`
  已加载、媒体查询 `max-width:575.98px` 也生效。
- CAS 的 `.bg` 是 `height:100% + overflow:hidden`，`.loginbox` 是其绝对定位子元素；
  当 Android WebView 中 body 的百分比高度未撑开时，`.bg` 高度为 0，固定定位的
  `.mobile` Logo 仍显示，而登录框被 `overflow:hidden` 裁掉。这与截图一致。
- 已读取 CAS 页面、`login.css` 与 `logo-login.png` 做对照；未使用任何账号信息。

### 代码改动

1. `AcademicWebActivity` 检测到 `#com_from`/`.loginbox` 登录页后注入
   `LOGIN_LAYOUT_FIX_JS`：
   - 先把 `html/body` 设为 100% 高度，把 `.bg` 设为 `100vh` 并允许纵向滚动，保留
     原 CAS 的移动端布局与手机/微信登录切换；
   - 500ms 后如果 `#com_from` 仍不可见（或 `.bg` 高度 <100px），则把
     `.loginbox/.right` 改为普通文档流、隐藏 `.mobile/.right_mobile/.mmm`，强制显示
     `#com_from` 用户名/密码/验证码表单。只影响带 CAS 登录结构的页面。
2. 登录页顶部增加「刷新」按钮（`loginPageShown` 状态），可重载当前登录页；原
   「继续读取」按钮保留给非登录、非教务的过渡页。
3. `versionCode=9 / versionName=0.4.1`，`SampleData.VERSION=0.4.1`。

### 验证

- `testDebugUnitTest`：**32 项全部通过**（未新增单元测试；布局修复依赖 WebView，
  无法用 JVM 单测验证）。
- `assembleRelease` 成功；`apksigner` v2 校验通过；`aapt2 dump badging` 确认
  `versionCode=9 / versionName=0.4.1`；APK 58,559,427 字节，
  SHA256 `84fa6791340a2bdce06e7936bb5ffec62abcda2b163143015a8973ebcd3f0d`。
  证据：`docs/evidence/build-release-v0.4.1.log`、`apk-verify-v0.4.1.txt`、
  `apk-badging-v0.4.1.txt`、`apk-sha256-v0.4.1.txt`。
- 嵌入 JS 通过 `node --check`。
- **未验证**：修复后的 CAS 登录页在 Android WebView 真机上是否显示表单；需要用户安装
  0.4.1 后重新点登录并复核。如果仍只看到 Logo，截图中的登录框布局仍异常，需要继续
  获取真机页面计算样式。

交付（0.4.1）：

- APK：`dist/hezhi-assistant-0.4.1.apk`；
- 源码包：`dist/hezhi-assistant-0.4.1-source.zip`（最终构建后生成）；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学校助手-0.4.1/`。

## V0.4.0 记录（教务直连重构课程表 + 教务中心）

需求：根据用户提供的学校统一身份认证入口（`hfzy.vpn.htc.edu.cn` 的 WebVPN 包装
CAS，service 指向 `zygl.htc.edu.cn:9080/edu_major/`），按 `zfnew` 的正方教务只读
接口参考重构课程表功能，并加入新功能。

### 登录链路与参考核对

1. 用户入口的 CAS 实际主机是 `dl.htc.edu.cn`，WebVPN token 为
   `3fcd2ad6ffa12167dd64a6226077d35a`；`zygl.htc.edu.cn` 校外无法解析。
2. 学校 WebVPN 前端 bundle 的地址规则已反推并在单测固化：
   token = AES-128-CBC(host, key="CASB2021EnLink!!", iv 同 key) 的十六进制密文；
   三组网关页面已出现的 token 与计算值一致。`zygl.htc.edu.cn` →
   `485c369d7b5cc56ea1d925b375b91fec`。
3. 未登录探测：教务 WebVPN 入口
   `https://hfzy.vpn.htc.edu.cn:10443/https/webvpn485c.../edu_major/` 302 到
   `/enlink/sso/login` → 302 到学校统一认证 CAS → 200（统一认证平台登录页）。
   证据：`docs/evidence/academic-webvpn-probe-v0.4.0.txt`。
4. 实现不收集账号密码；打开 WebVPN 包装的教务入口，由学校官方页面完成 CAS 登录；
   若 CAS/教务重定向到校外无法解析的 `zygl.htc.edu.cn`，自动改写为 WebVPN 包装地址
   （`WebVpnUrls.proxyIfInternal`）。
5. 登录后的只读请求在 WebView 页面上下文内用 XMLHttpRequest 发出（自动带 WebView
   Cookie，并走 WebVPN 自己的前端改写），没有把 Cookie 交给原生网络栈。

### 功能改动

1. 新增 `app/src/main/java/com/hezhi/assistant/academic/`：
   - `AcademicWebActivity`：登录/只读查询桥（课表、成绩、考试、调课消息、空教室、校历）；
   - `AcademicParsers`：新版 JSON（`kbList`/`items`）与旧版 HTML 课表解析，周次/节次/
     成绩统计/考试时间/空教室字段解析；同课程同节次不同周次合并；
   - `AcademicUrls`：候选 `edu_major`/`jwglxt` 上下文根和请求参数；
   - `WebVpnToken` / `WebVpnUrls`：WebVPN 令牌与校内地址包装；
   - `AcademicCenterActivity`：成绩、考试、调课消息、空闲教室只读页面；
   - `AcademicSessionStore`、`AcademicModels`：会话标记（不含密码）与模型。
2. `Course` 增加 `teacher`、`campus` 字段并兼容旧 JSON；课程编辑/明细显示教师和校区。
3. `MainViewModel` 新增教务状态、同步应用（只替换 `source=zf`，保留图片/手动课程）、
   校历开学日期写入、周末/晚课显示设置、教务会话清理。
4. `TimetableScreen` 新增教务同步卡片、学期选择面板、今日课程、周末/晚课开关、
   「教务中心」入口；图片导入保留为备用方式。
5. 自检新增第 5 项：合成正方响应解析 + WebVPN 令牌校验（不发送网络请求）。
6. 新增 `jsoup 1.18.3` 依赖（旧版 HTML 课表表格），README、参考资料、第三方声明同步更新。
7. 参考源码 `reference/zfnew/` 已保存。

### 验证

- `testDebugUnitTest`：**32 项全部通过**（新增 8 项教务/周次/WebVPN 令牌/地址测试）；
  归档：`docs/evidence/unit-tests-v0.4.0/`、`tests-summary-v0.4.0.txt`。
- `assembleRelease` 成功；`apksigner` v2 校验通过；`aapt2 dump badging` 确认
  `versionCode=8 / versionName=0.4.0`；APK 58,559,427 字节，
  SHA256 `3d696387dae32d547da28cc8b65897858803c0236f7ed9b18cac1e9d9ddb466f`。
  证据：`docs/evidence/build-release-v0.4.0.log`、`apk-verify-v0.4.0.txt`、
  `apk-badging-v0.4.0.txt`、`apk-sha256-v0.4.0.txt`。
- 本地 JS 语法检查：`CHECK_PAGE_JS` 与 `FETCH_JS` 通过 `node --check`。
- **未验证（需真机 + 本人账号）**：
  - Android WebView 实际渲染学校 CAS/WebVPN 页面、验证码显示、登录成功后的
    WebVPN 网关会话与教务自身 CAS 跳转；
  - 正方课表/成绩/考试/调课/空教室接口在本校真实部署上的返回字段和端点差异；
  - 教务中心各页在真机上的滚动、大字体、状态栏/键盘避让；成绩/考试等隐私数据只在
    页面内存中显示，未落盘；
  - 清除教务会话是尽力而为，路径不同的 Cookie 可能残留。

交付（0.4.0）：

- APK：`dist/hezhi-assistant-0.4.0.apk`；
- 源码包：`dist/hezhi-assistant-0.4.0-source.zip`（最终构建后生成）；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学校助手-0.4.0/`。

## V0.3.2 记录（抖音商城登录 + 全 App UI 统一）

需求：继续完成抖音商城登录接入；把「取件码」页的 UI（固定标题、白色卡片、间距、
按钮样式）应用到课程表、学习通、身份码三页。

### 抖音商城登录

1. `Platform` 新增 `DOUYIN("抖音商城")`，品牌色 `#FE2C55`。
2. 新增 `DouyinAdapter`（`data/pickup/platform/douyin/`）：
   - `loginMode = WEBVIEW`，入口 `https://www.douyin.com/jingxuan`（未登录会弹
     扫码/短信/密码面板；站根与 sso 可能落验证码中间页）；
   - 登录成功判定：Cookie 出现 `sessionid`（或 `sessionid_ss`）；token 保存整段
     Cookie，`extra` 保存 `uid_tt / sid_tt / ttwid`；
   - `checkAlive` 本地判定 token 里是否仍有 `sessionid`（买家侧没有可靠轻量探活接口）；
   - `fetchExpressList` 返回空、`fetchPickupCode` 返回 null：**不伪造订单数据**。
     抖音买家订单没有公开 API；抖店 `/order/searchList` 需要商家 app_key/access_token，
     买家 web 接口需要 `X-Bogus`/`msToken` 签名，当前未逆向。
3. 新增 `DouyinLoginActivity`：原生 WebView（规避 Compose 容器 WebView 不出帧），
   加载登录页，每 800ms 读 `CookieManager.getCookie("https://www.douyin.com")`，
   出现 `sessionid` 即回传整段 Cookie 并关闭。
4. `PickupAccountViewModel.saveDouyinCookies()`：解析 Cookie → `session.upsert` →
   刷新登录态；解析不到 `sessionid` 提示重新登录。
5. `PickupAccountScreen`：平台总览从一行 5 个改为 **2 行 × 3**（新增
   `PlatformStatusCard`），新增「抖音商城 · 网页登录」表单和「打开抖音登录」按钮。

### 全 App UI 统一

- `PickupPageTokens` 重命名为 `HezhiPageTokens`，成为全 App 设计变量：页面/卡片/文字/
  边框/主按钮/禁用按钮颜色，18dp 卡片、12dp 控件与按钮、20dp 内容边距、16dp 卡片内边距、
  2dp 阴影、1dp 描边、46dp 按钮高度。
- `GlassSurface` / `GlassCard`：26dp→18dp 圆角、10dp→2dp 阴影、玻璃渐变→纯白卡、
  白色高光边框→1dp `Hairline`；`GlassIconButton` 同步改为白底/细边框/2dp 阴影。
- `HezhiPrimaryButton` / `HezhiSecondaryButton`：胶囊→12dp 圆角、46dp 高；主按钮
  `Ink`→藏青 `#174B8E`，与取件页「身份码取件」一致；`TagChip` 选中色、`HezhiTextField`
  圆角/边框/聚焦色同步。
- 底部导航选中态（Liquid Glass 与旧静态底栏）由 `Ink` 改为藏青主色。
- 课程表、学习通、身份码三页与取件页统一为：
  `Column(statusBarsPadding)` → 固定标题区（20dp 横向边距）→ `LazyColumn(weight(1f))`
  内容（top 4dp，20dp 横向，bottom nav+110dp，条目间距 16dp）。标题移出滚动容器，
  不再滚动到状态栏下面；删除不再使用的 `statusTop`。

### 验证

- `compileDebugKotlin` 成功；`testDebugUnitTest` **24 项全部通过**；
- `assembleRelease`（versionCode 7 / versionName 0.3.2）成功；`apksigner` v2 校验通过；
  `aapt2 dump badging` 确认 `versionName='0.3.2'`；
- 代码级：`grep` 确认无 `PickupPageTokens` 残留；`Platform.DOUYIN` 已注册到
  `PickupGraph`、账号页卡片与登录分支；`ExpressViewModel.platformLabel` 覆盖 DOUYIN。
- **未验证（需真机）**：抖音网页登录在真机 WebView 中是否能正常显示/扫码、是否能拿到
  `sessionid`；四页固定标题在真机滚动/字体 2.0x 下的视觉与状态栏避让；抖音订单接口未接入，
  登录后取件页不会出现抖音数据（这是有意为之）。
- 抖音登录如果真机抓不到 `sessionid`，优先检查：WebView UA 是否去掉 `; wv`、
  `CookieManager` 是否包含 HttpOnly Cookie、登录后是否跳到 `www.douyin.com` 域。

交付（0.3.2）：

- APK：`dist/hezhi-assistant-0.3.2.apk`；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学校助手-0.3.2/`；
- 证据：`docs/evidence/unit-tests-v0.3.2/`、`build-release-v0.3.2.log`、
  `apk-verify-v0.3.2.txt`、`apk-badging-v0.3.2.txt`、`apk-sha256-v0.3.2.txt`。

## V0.3.1 记录（取件页合并与 UI 修复）

需求：把「取件码」App 原来的两个页面合并成一个主页；彻底删除「解析取件信息」和
「已保存的取件码」；把快递平台内容直接放到主页；新增「身份码取件」直跳；修复标题
重叠/裁切并统一设计变量。

### 结构调整

1. **合并页面**：`PickupScreen` 不再打开 `PickupCenterActivity` 的快递分段，改为在主页内
   直接调用 `ExpressScreen(embedded = true)`。原来的「打开快递平台」入口卡从取件页移除。
2. **删除解析模块**：`PickupParser.kt`、`PickupParse`、`MainViewModel.parseAndSavePickup`、
   `SampleData.PICKUP_SMS / PICKUP_API`、`PickupParserTest` 全部删除。
3. **删除已保存列表**：`PickupCode` 模型、`LocalStore.loadPickups / savePickups`、
   `MainViewModel._pickups / pickups / _pickupResult / pickupResult / markPickupPicked`、
   `PickupCard / PickupField / PickupParseCallout / sourceLabel`、`formatLocalTime` 全部删除；
   `pickups.json` 不再读写。
4. **快递内容入主页**：`PickupScreen` = 固定标题区 +「身份码取件」+ 内嵌 `ExpressScreen`；
   `ExpressScreen` 的 `embedded` 横向内边距由 16dp 对齐到 20dp，主卡阴影 3dp 对齐到 2dp。
5. **身份码直跳**：`HezhiApp` 传入 `onOpenIdentity = { tab = 3 }`；按钮点击直接切到底部
   「身份码」Tab，经过 `LiquidGlassFloatingTabBar` 高亮选中，不经过任何中间 Activity。
6. **底部导航**：仍是「课程表 / 学习 / 取件 / 身份码」四项；取件页高亮「取件」，
   点「身份码取件」后高亮「身份码」。

### UI 修复

- **标题重叠/裁切**：根因是标题 `ScreenHeader` 原本放在 `LazyColumn` 的第一个 item 里，
  `contentPadding` 只保证静止时标题在状态栏下方；一旦滚动，标题会滑到状态栏图标下面
  并被屏幕顶边裁切。修复：标题区移出滚动容器，根布局先 `statusBarsPadding()`，
  `ExpressScreen` 只占剩余 `weight(1f)` 区域滚动；标题仍只由 `ScreenHeader` 绘制一次，
  没有新增 overlay、zIndex 或遮罩。
- **颜色割裂**：新增 `PickupPageTokens`（页面背景、卡片背景、主/次文字、边框、
  主按钮、禁用按钮、错误色）；`PickupCenterTheme` 的 `lightColorScheme`、
  `PickupBrand` 与取件页按钮全部改为引用这些 token，不再散落写死。
- **形状/间距/阴影**：卡片 18dp、控件与按钮 12dp、内容边距 20dp、卡片内边距 16dp、
  阴影 2dp、描边 1dp 统一在 token 中；`PickupCenterTheme` 显式传入 `HezhiShapes`。
- **大字体**：标题区、按钮均无固定高度（按钮用 `heightIn(min = 46.dp)` + 垂直内边距，
  文字可换行），标题使用 `weight(1f)` 的单行/可换行 Text；ExpressScreen 自身沿用
  Material 自适应布局。系统字体放大到 2.0x 时的最终视觉效果仍需真机确认。
- **Tab 切换文字重叠**：`AnimatedContent` 原先是 220ms 淡入 + 150ms 淡出同时进行，
  切换瞬间新旧两页标题会叠在同一位置；改为先出后进（120ms 出、延迟 120ms 后 180ms 入），
  两页标题不再同时可见。

### 验证

- `testDebugUnitTest`：**24 项全部通过**（原 29 项 - `PickupParserTest` 4 项 -
  `LocalStoreTest.updatesPickedStatusAndSurvivesReload` 1 项；`LocalStoreTest` 其余 3 项
  不再包含取件码数据）。
- `assembleRelease`（v0.3.1，versionCode 6）成功；`apksigner` v2 校验通过；
  `aapt2 dump badging` 确认 `versionName='0.3.1'`。
- 代码级验证：全仓搜索 `PickupParser`、`PickupCode`（本应用包）、`loadPickups`、
  `savePickups`、`pickups.json`、`parseAndSavePickup`、`markPickupPicked` 均无残留；
  `MainViewModel` 不再有取件码状态；`PickupScreen` 不再接收 `viewModel`。
- **未完成（需真机）**：标题在实际设备滚动/系统字体 2.0x 下的视觉、内嵌 `ExpressScreen`
  的真实滚动与底部导航避让、身份码直跳的高亮动画，都需要安装 APK 后确认；本环境没有
  adb/模拟器，不能用单测代替。

### 人工验证清单

1. `grep -R "PickupParser\|parseAndSavePickup\|markPickupPicked\|loadPickups\|savePickups\|pickups.json" app/src` 应为空
   （平台包内同名的 `com.fengkao.timetable.data.pickup.model.PickupCode` 不属于本页，保留）；
2. 打开「取件」：不应出现短信/JSON 切换、输入框、填入示例、解析并保存按钮，也不应出现
   待取/已取统计和列表；应直接看到快递查询卡与包裹分段；
3. 点「身份码取件」：应立即切到底部「身份码」页，底栏高亮「身份码」，无中间 Activity；
4. 在快递内容区滚动：标题「取件码」保持固定在状态栏下方，不与状态栏图标重叠、不被
   屏幕顶边裁切；
5. 系统字体调到 2.0x：标题/按钮随字号增高，不出现固定高度裁切；快递卡片可滚动；
6. 「关于 → 运行自检」应通过 startup / timetable / learning / identity / restart 五项，
   不再包含取件码解析项。

交付（0.3.1）：

- APK：`dist/hezhi-assistant-0.3.1.apk`；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学校助手-0.3.1/`；
- 证据：`docs/evidence/unit-tests-v0.3.1/`、`build-release-v0.3.1.log`、
  `apk-verify-v0.3.1.txt`、`apk-badging-v0.3.1.txt`、`apk-sha256-v0.3.1.txt`。

## V0.3.0 记录（Liquid Glass 悬浮底栏）

用户要求在项目内实现 Stringers Motion 的
[Liquid Glass Floating Tab Bar](https://stringers.io/motion/code/expo/liquid-glass-floating-tabbar.tsx)，
完整保留参考的弹簧/时序/缓动参数，按现有结构与命名接入，不引入参考之外的新依赖。

任务最初按 React Native / Expo 双端提出，但工作区里没有 Expo 工程；经澄清，用户确认目标是
本 Android 原生工程并选择“就改这个 Android 原生工程的悬浮底栏”。据此：

1. `reference/stringers-motion/` 保存用 curl 拉取的参考源码（1553 行）与来源说明；
2. `ui/liquidglass/LiquidGlassEngine.kt` 逐项移植 `makeEngine()/update()/select()/fire()/
   dragPos()/touch*()`：选择 `230/22`、拖动 `420/30`、抬起 `340/27`、抽屉 `150/15`
   （开 `14.5` / 关 `19`）、按压 `520/30`、标题 `130/23`、瓦片 `420/30`；`dt` 夹到 0.1s、
   按 240Hz 子步积分；`LOOP = 5.5s`、`START_DELAY = 0.5s` 与 10 条事件表原样保留；
   `smooth()` 缓动与放大镜拉伸/压缩/前导系数一致；
3. `ui/liquidglass/LiquidGlassFloatingTabBar.kt` 用 Compose Canvas 重建玻璃折射场、
   选中胶囊、按下/拖动抬起的 1.3x 放大镜与红/青色散边缘；手指只命中底栏，22dp 抬起空间
   放行页面手势；四个透明语义节点提供 `Role.Tab`/`selected`；
4. `HezhiApp.kt` 接入原四个 Tab；系统关闭动画时回退旧的 `GlassBottomBar`；
5. 没有新增 Gradle 依赖：参考的 Skia/Reanimated/Gesture-Handler/expo-haptics 均未引入，
   触觉改用平台 `HapticFeedbackConstants.CLOCK_TICK`。

参考演示页的手机壳、假 feed、`+` 按钮和 11 个编辑工具是演示壳，不属于本应用的校园业务，
没有搬进产品界面；相应弹簧与自动演示事件在引擎里保留，`autoDemo = true` 可复现 5.5s 循环。

验证状态：

- `testDebugUnitTest`：**29 项全部通过**（新增 4 项 `LiquidGlassEngineTest`：常量与事件表、
  选择弹簧收敛、参考手势的最近 Tab 选择、自动演示与触屏停止）；
- `assembleRelease`（v0.3.0，versionCode 5）成功；`apksigner` v2 校验通过；
  `aapt2 dump badging` 确认 `versionName='0.3.0'`、`minSdk 26`、`targetSdk 35`；
- **未完成（需要你安装后确认）**：本构建环境没有 adb / 模拟器，无法验证 60fps 手感、
  真机触觉、系统字体放大下的标签排布，以及“移除动画”开关的回退路径。这些项目的结论
  请以真机为准，本文不用单测代替。

交付（0.3.0）：

- APK：`dist/hezhi-assistant-0.3.0.apk`（56 MB；SHA-256 见
  `docs/evidence/apk-sha256-v0.3.0.txt`）；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学校助手-0.3.0/`；
- 证据：`docs/evidence/unit-tests-v0.3.0/`、`build-release-v0.3.0.log`、
  `apk-verify-v0.3.0.txt`、`apk-badging-v0.3.0.txt`；
- 设计取舍与逐项参数对照：`docs/LIQUID_GLASS_TAB_BAR.md`。

## V0.2.2 修复记录（依据 v0.2.1 自检回传）

用户回传的 v0.2.1 自检报告（`startup` 已显示 `v0.2.1`）中：

- 8 门课程的字段与样本完全一致，ML Kit 宽松周次解析已生效（`1-16`、`2-165` 等）；
- 仍有 2 门不一致：
  - `高等数学` 被读成 `高等教学`；
  - `大学英语` 的教室 `教B203` 被读成 `敦B203`，导致教室缺失。

对应修复：

1. 自检样本改为**白底、无彩色卡、无装饰竖条**，课程名字号 34px、周次/教室 26px，
   继续使用显式 SC 字形。去掉了 ML Kit 会识别成 `|` 的绿色竖条，减少低对比背景上的
   字形混淆；期望字段不变。
2. `roomCandidate` 新增“单字前缀 + 楼栋编码”的识别，并把 ML Kit 常见误读的
   `敦/效/敢` 单字前缀归一为 `教`；新增 `SyntheticSampleHostOcrTest.normalizesOcrConfusedRoomPrefix`
   回归。
3. 新增 `SyntheticSampleHostOcrTest.parsesRegeneratedSelfTestSample`：用宿主 RapidOCR
   对新样本生成的 **49 行夹具** 回归 10 门课程全部字段；它只验证版面解析与新样本可读性，
   **不能代替 ML Kit 真机结果**。

当前验证状态：

- `testDebugUnitTest`：**25 项全部通过**；
- `assembleRelease`（v0.2.2，versionCode 4）成功；v2 签名校验通过；
- **v0.2.2 的 ML Kit 真机自检尚待用户重跑**。如果仍失败，报告中的版本应为 `v0.2.2`，
  `rawOcrText` 可继续用于判断是否还有其他字形误读。

交付（0.2.2）：

- APK：`dist/hezhi-assistant-0.2.2.apk`（56 MB；SHA-256 见
  `docs/evidence/apk-sha256-v0.2.2.txt`）；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学校助手-0.2.2/`；
- 证据：`docs/evidence/unit-tests-v0.2.2/`、`build-release-v0.2.2.log`。

## V0.2.1 修复记录（依据用户真机自检回传）

用户安装并运行后回传了自检 JSON：`startup / learning / pickup / identity / restart`
通过，只有 `timetable` 失败；报错为 10/10 门课程被识别出来，但字段与样本不一致：

- 实际识别出的课程名包含 OCR 噪声或周次，如 `高等教学1-16`、`大学英语1-165`、
  `思想政改治1-165`、`数术数字媒体本技`；周次字段为空；
- 原文还可以看到 `1-16`（漏“周”）与 `1-165`（“周”被读成 5）等周次写法。

已定位并修复的两个问题：

1. **自检样本的字体字面错误**：`tools/make_sample_timetable.py` 用
   `ImageFont.truetype(NotoSansCJK-Regular.ttc)` 时默认取了第 0 个字面
   （Noto Sans CJK **JP**）。JP 字形中的「数 / 学 / 治 / 媒 / 听 / 高」与简体中文
   字形不同，ML Kit 的简体中文模型因此读成「教 / 改 / 术」等，正好对应回传中的
   「高等教学」「思想政改治」「数术数字媒体本技」。
   - 修复：脚本显式选择 `.ttc` 中名字含 `SC` 的字面（实际为 index 2），重新生成
     `app/src/main/assets/samples/timetable_sample.png` 并同步 expected JSON；
     期望字段未变（仍是 10 门课程）。宿主侧 RapidOCR 对重生成图片的 sanity 检查中，
     10 门课程名、周次、教室均能按简体字形正常读出（**宿主 OCR 不代表 ML Kit**）。
2. **ML Kit 周次漏字/误字**：解析器原来只接受带“周”的标准周次，导致 `1-16` 被并进
   课程名。现在接受整行 `1-16`、`1-165`、`1-165(单)` 等宽松周次，并统一归一化为
   `1-16周` / `1-16周(单)`；只对“整行是周次”的行生效，避免误吃课程名中的数字。
   - 新增 JVM 测试 `TimetableParserTest.parsesMlKitLooseWeekLines`（把 “周” 删掉或
     模拟 “周→5”）；
   - 自检 `startup` 详情新增 `v0.2.1` 版本号，下次回传可直接确认 APK 版本。

当前验证状态：

- `testDebugUnitTest`：**23 项全部通过**（新增 1 项宽松周次测试）；
- `assembleRelease`（v0.2.1，versionCode 3）成功；APK v2 签名校验通过；
- **尚未在手机上重跑 v0.2.1 自检**：本构建环境无法调用 ML Kit；请安装下方 v0.2.1 APK
  后在“关于 → 运行自检”里再跑一次。若仍失败，请用报告中的版本号（应为 0.2.1）和
  `rawOcrText` 判断，继续定位字面问题或 ML Kit 模型问题。
- V0.2.0 的失败报告不是单元测试结果，已按真实设备报告记录在案；不需要以旧 APK 的通过
  作为当前版本的验收结论。

交付（0.2.1）：

- APK：`dist/hezhi-assistant-0.2.1.apk`，SHA-256 见 `docs/evidence/apk-sha256-v0.2.1.txt`；
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学校助手-0.2.1/`；
- 证据：`docs/evidence/unit-tests-v0.2.1/`、`build-release-v0.2.1.log`。

## V0.2.0 增补验收（本次用户更新）

用户追加要求：按 nigong-HAUTers 最新源码更新取件码/快递身份码，修复真实课表图片导入
错误，并尽量照搬好 UI 与好功能。本次实际完成：

| 项目 | 状态 | 证据/说明 |
| --- | --- | --- |
| nigong-HAUTers V1.0.20 源码快照 | 完成 | `reference/nigong-HAUTers/`；MIT 许可在 `third_party/nigong-HAUTers-LICENSE.txt` |
| 五平台取件/快递数据层与登录/身份码 UI | 代码移植并编译通过 | `com/fengkao/timetable/data/pickup/**`（28 文件）、`ui/pickup/**`（12 文件）；`PickupCenterActivity` 承载 |
| 主页访问入口 | 完成 | 「取件」「身份码」两页顶部 `PlatformPickupBanner` → 快递平台中心 |
| 平台账号登录/短信/通知/身份码倒计时/全屏 | 按原仓库代码移植；**未做真实账号与真机验证** | 需在手机安装后由用户登录本人平台账号测试 |
| 真实课表解析修复 | 完成（宿主 OCR 夹具回归） | `samples/timetable_real_sample.jpg`；`user_timetable_ocr.tsv`；`RealTimetableParserTest` 断言 15 门课程、全部周次/节次/教室正确，`warnings` 为空 |
| 课表 OCR 小图上采样 | 完成 | `TimetableImporter.upscaleForOcr`，最大边 < 1400 时放大到约 1600 |
| 课表按周切换/开学日期 | 完成（JVM 测试通过） | `CourseWeeks.kt`、`TimetableScreen` 的 `WeekNavCard`、`LocalStore.saveSetting/loadSetting`、`CourseWeeksTest`、设置持久化测试 |
| 顺丰 MIMP 会话保活 | 代码移植并编译通过；未真机验证 | `SfKeepAliveScheduler.kt`、`SfKeepAliveReceiver`、WorkManager 2.10.0、清单 Receiver |
| 第三方许可/致谢 | 完成 | `THIRD_PARTY_NOTICES.md`、AboutSheet 更新、README 更新 |
| 测试 | 22 项 JUnit 全部通过 | `LocalStoreTest` 4、`ChaoxingParsersTest` 6、`PickupParserTest` 4、`CourseWeeksTest` 3、`RealTimetableParserTest` 1、`TimetableParserTest` 4 |
| Release APK、源码 zip、文档与共享目录 | 完成/见文末哈希 | 构建日志与哈希在 `docs/evidence/`；APK 版本 0.2.0 |

交付产物（本工作副本与共享目录）：

- APK：`dist/hezhi-assistant-0.2.0.apk`（56 MB；debug 证书签名的 release，v2 签名校验通过）；
  SHA-256 `1d91534af6178223667c180162aa0d70cb497d8544fbf3c79ecd9d3dc7e8b38e`。
- 源码包：`dist/hezhi-assistant-0.2.0-source.zip`；源码、文档、证据、四份参考项目快照
  与第三方许可证均在其中。源码包自身的哈希见共享目录的 `SHA256SUMS.txt`。
- 共享目录：`/sdcard/Download/DSH-Go/合肥职业技术学校助手-0.2.0/`（APK、源码包、
  README、ACCEPTANCE、THIRD_PARTY_NOTICES、SHA256SUMS）；0.1.0 的旧目录保留不改。

仍未完成（与 V0.1.0 相同的环境限制）：

- 真机安装与 UI 自检：本会话无法操作手机安装确认框（无障碍未开启、用户未完成 handoff）；
- 真实学习通账号与五平台账号登录、短信/通知授权、平台风控、顺丰保活与实时身份码：
  工作副本没有凭据，且这些都需要手机上的用户操作；
- Android 真机 ML Kit 对用户真实课表图片的识别结果：本次用宿主 OCR（RapidOCR）文本
  夹具验证了版面解析，但不把宿主 OCR 当作 ML Kit 真机结果。

## 总体状态

- **已完成**：参考项目分析、Android 工程骨架、四个功能模块、本地持久化、构建脚本、
  25 个 JVM 单元测试、Debug/Release APK 构建、APK 签名与资源检查、合成样本与自检入口；
  V0.2.0 的五平台平台中心、真实课表夹具修复、周次切换、顺丰保活与许可文档，以及
  V0.2.1 的自检样本简体字形修复和 ML Kit 宽松周次解析、V0.2.2 的样本去噪与教室前缀兜底。
- **未完成（需要手机上的用户操作）**：APK 真机安装后的 UI 自检、真实学习通账号登录/
  待办拉取、在官方页面完成一项待办后的状态刷新。原因：
  1. 本次构建环境无法直接操作手机安装确认框（`mcp__phone__android_shell` 未开启，
     无障碍未开启；handoff 被用户中止）；
  2. 工作副本没有用户的学习通凭据；真实学习通账号不在无凭据情况下冒用。

## 步骤 1：读取参考仓库并输出模块对照表

| 项目 | 状态 | 证据 |
| --- | --- | --- |
| README、目录结构、依赖清单、已有模块 | 完成 | `docs/REFERENCE_ANALYSIS.md` |
| 四个目标功能的参考模块位置 | 完成 | 同文件“目标功能模块对照表” |
| 三个结论（可直接复用 / 需改造 / 缺失需自实现） | 完成 | 图片导入=缺失需自实现；学习通待办=需改造；取件码=需改造；身份码=需改造 |

## 步骤 2：建立项目骨架并写入学校标识

| 验收点 | 状态 | 证据 |
| --- | --- | --- |
| 可构建的 Android 工程 | 完成 | `app/build.gradle.kts`；`gradle assembleRelease` 成功；APK 在 `dist/` |
| 四个功能入口存在 | 完成 | 底栏四页：`TimetableScreen`、`LearningScreen`、`PickupScreen`、`IdentityScreen` |
| 写入“合肥职业技术学校” | 完成 | `strings.xml` 的 `school_name`；四页 Header 的 eyebrow；关于页；`SampleData.SCHOOL` |
| 与步骤 1 对照表一一对应 | 完成 | 模块落点见对照表最后一列 |

## 步骤 3：图片导入课程表

实现：`TimetableOcr`（ML Kit 中文 OCR）→ `TimetableParser`（表头列/节次行/课程块几何解析）
→ `TimetableImporter`（失败二值化预处理重试）→ 课表网格与课程明细 → 校正面板。

| 验收点 | 状态 | 证据 |
| --- | --- | --- |
| 接收图片 | 完成（代码 + 系统 Photo Picker） | `TimetableScreen` 的 `PickVisualMedia` |
| OCR 原文输出 | 完成（界面/自检可显示） | `ImportResultSheet` 的“查看 OCR 原文”；`SelfTestReport.rawOcrText` |
| 抽取课程名/周次/星期/节次/教室 | 代码完成；JVM 解析 5 项测试通过 | `TimetableParserTest`（4 项）+ `RealTimetableParserTest`（用户真实课表夹具） |
| 写入本地存储 | 完成；`LocalStoreTest` 验证跨实例读取 | `LocalStore`；单元测试 4 项通过 |
| 输出可读课表视图 | 完成 | `WeekGridCard` 网格 + `CourseRowCard` 明细 + `WeekNavCard` 周次切换 |
| 给定样本 10 门课程字段完整解析 | **仅宿主侧合成 OCR 测试通过；真机 ML Kit 自检未执行** | 合成样本 `samples/timetable_sample.png`；合成 OCR 文本行回归 10/10 |
| 用户真实课表图片结构解析 | 完成（宿主 OCR 夹具） | `samples/timetable_real_sample.jpg` + `user_timetable_ocr.tsv`；15 门课程、`warnings` 为空；不代替 ML Kit 真机结果 |
| 失败后人工校正 | 完成 | OCR 失败/字段不完整时 Sheet 显示原文 + “手动添加课程”；每门课程可编辑/删除 |

说明：V0.2 已收到用户提供的真实课表图片（`samples/timetable_real_sample.jpg`），并用
宿主 OCR 文本验证了周次、中文节次行、多门课、教师行、跨列合并等版面问题。ML Kit
中文模型已打包进 APK，但真机 OCR 结果仍需要安装后在“关于 → 运行自检”确认。

## 步骤 4：学习通待办

实现：`ChaoxingApi`（AES 加密密码登录、CookieJar、课程/作业/考试/通知）、
`ChaoxingParsers`、`SessionStore`、`ChaoxingWebActivity`（验证码/扫码网页登录、
官方任务页面）、本地演示模式。

| 验收点 | 状态 | 证据 |
| --- | --- | --- |
| 登录与会话保持 | 代码完成（密码登录 + 网页登录 + Cookie 持久化） | `ChaoxingApi.login`、`SessionStore`、`ChaoxingWebActivity` |
| 待办列表（作业/考试/签到等） | 代码完成；页面/JSON 解析 6 项单测通过 | `ChaoxingParsersTest` |
| 按类型的执行入口 | 完成 | 任务卡“去处理”→ 带会话 WebView 打开官方页面 |
| 执行结果回传 | 真实模式：返回 App 后重新拉取，服务端状态由官方页面决定；演示模式：`标记完成`→状态“已完成” | `LearningScreen`、`MainViewModel.completeDemoTask`、自检 `learning` 检查 |
| 真实账号列出全部待办并完成一项后服务端变为已完成 | **未验证（阻塞：没有真实账号凭据，且未完成真机安装）** | 自检的 learning 项使用本地演示，不代表真实服务端；真实登录需要在 App 中由用户输入 |

边界：**没有实现自动答题、代签到、自动提交作业**；只读拉取 + 官方页面执行入口。
如果题目要求“服务端完成”必须由程序自动提交作业/签到，本实现有意不满足该部分，
需要改成用户本人操作 + 刷新。

## 步骤 5：取件码

V0.3.1 实现：`PickupScreen` 单页 = 固定标题区 +「身份码取件」按钮 + 内嵌
`ExpressScreen(embedded = true)`；本机解析与已保存列表已删除。

| 验收点 | 状态 | 证据 |
| --- | --- | --- |
| 单页结构（不再有主页 → 快递平台切换） | 完成 | `PickupScreen.kt`；无 `PlatformPickupBanner` 调用 |
| 快递内容直接显示在主页 | 完成（代码） | `PickupScreen` 内嵌 `ExpressScreen` |
| 「身份码取件」直跳身份码页 | 完成（代码） | `HezhiApp` 的 `onOpenIdentity = { tab = 3 }` |
| 解析模块与已保存列表确实删除 | 完成 | 全仓无 `PickupParser` / `PickupCode`（本应用）/ `loadPickups` / `savePickups` / `pickups.json` |
| 五平台取件码/包裹聚合 | 代码移植并编译通过；**未真实账号/真机验证** | `com.fengkao.timetable.ui.pickup.ExpressScreen`；真实账号与短信/通知权限需用户测试 |
| 真机 UI 回归 | 未执行（同安装阻塞） | 需安装 APK 后检查标题、滚动避让与直跳高亮 |

## 步骤 6：各种软件快递身份码

实现：`IdentityScreen` 表单、`LocalStore.identity_codes.json` 持久化、
`IdentityBarcodeGenerator`（Code128/QR）、全屏出示、删除确认。

| 验收点 | 状态 | 证据 |
| --- | --- | --- |
| 新增条目（软件名、身份码、有效期、绑定账号） | 完成 | 表单与 `MainViewModel.saveIdentity` |
| 本地持久化 | 完成；`LocalStoreTest` 验证跨实例读取 | `LocalStoreTest` 3 项通过 |
| 查询入口原样取回 | 完成（同一 `id` 字段原样读取） | `LocalStoreTest.persistsRemainingDataTypesAcrossInstances` |
| 重启后仍存在 | 代码路径：文件持久化；JVM 模拟重新实例读取通过；真机重启未执行 | `LocalStoreTest`，自检 identity/restart 项 |
| 展示入口/条码 | 完成（Code128，非 ASCII/长码 QR；全屏提高亮度） | `IdentityBarcodeGenerator`、`IdentityFullscreenDialog` |
| V0.2 淘宝/拼多多实时身份码 | 代码移植并编译通过；**未真实账号/真机验证** | `IdCodeScreen`、`IdCodeViewModel`、`PickupCenterActivity`（身份码分段）；完整 UI 来自 nigong-HAUTers |

## 步骤 7：四项回归

应用内已内置隔离目录自检（见 README“自检”），在真机安装后运行即可得到：

1. 启动与四入口；
2. 图片导入课表：ML Kit OCR → 解析 → 与 10 门期望字段比对 → 存储重读；
3. 学习通待办：演示登录 → 5 条待办 → 一键完成后状态已完成 → 重读；
4. 身份码：新增、重读、条码生成；
5. 重新构造 `LocalStore` 读取剩余三类数据（模拟重启）。原取件码解析/存储项随模块删除。

**当前状态：未在真机上执行。** 已完成的是：

- 宿主侧 24 项 JVM 单元测试全部通过（见 `docs/evidence/unit-tests-v0.3.1/`）；
- Release APK 构建、签名验证、manifest/ABI 检查通过（日志与哈希见 `docs/evidence/`）。

因此，按严格的“真机步骤 7 回归全部通过”标准，本次交付 **尚未完成最后一步**；
原因不是代码编译失败，而是本会话无法代替用户点手机安装确认框/开启无障碍，且没有真实
学习通账号。安装 APK 后打开“关于 → 运行自检”并导出报告即可完成该步骤；
后续也可以在此会话把导出报告贴回来，继续核对。

## 无用户真实样本时的处理分支

- 参考项目无 OCR → 自实现 ML Kit 管线；
- 图片 OCR 失败/字段不完整 → 二值化预处理重试 + 原 OCR 文本 + 手动校正；
- 学习通登录需要验证码/扫码 → `ChaoxingWebActivity` 官方网页登录；
- 取件码来源短信或接口 → 两条路径均实现；
- 身份码 V0.1 无可用接口 → 手动录入 + 本地保存；V0.2 增加平台实时码，但仍保留手动
  兜底，且真实平台账号尚未验证；
- 真机回归失败项 → 自检报告会给出逐项失败 detail，可回到对应模块修复。
