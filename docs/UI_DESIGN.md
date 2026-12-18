# UI 设计说明（参考 Stringers）

## 参考来源

- 开源项目：[komako-workshop/stringers](https://github.com/komako-workshop/stringers)（MIT）
- 主要参考文件：
  - `reference/stringers/design-md/apple/DESIGN.md` — iOS 26 Liquid Glass
  - `reference/stringers/design-md/things-3/DESIGN.md` — 列表、勾选、留白
- 使用方式：读取设计 token 与结构原则，写成 Android Compose 的自定义主题和组件；
  没有复制 Stringers 的品牌图标、插画、SwiftUI 或 Expo 源码。
- V0.2.0 新增参考：[zzhouse666/nigong-HAUTers](https://github.com/zzhouse666/nigong-HAUTers)
  （MIT）。其 V1.0.20 的 `ui/pickup/**` 被直接移植为“快递平台中心”，并保留它原来的
  深藏青主色、近白卡片和 Liquid Glass 控制层，使用户喜欢的界面原样可见；主界面仍
  沿用 Stringers 的墨色/玉绿体系。主题适配见 `com.fengkao.timetable.ui.theme` 与
  `com.fengkao.timetable.ui.glass`。

## 视觉主题

**安静、通透的校园工具**：冷白的 Air 底，内容在近白卡片上，玻璃只出现在底栏和
圆形操作按钮等薄控制层。整个界面以墨色/钛灰文字为主，只有玉绿色用于“已完成 / 正向”
和少数成功状态；不把身份码、课表这些内容卡片做成玻璃。

### 颜色 token（`ui/theme/Theme.kt`）

| 角色 | 值 | 用法 |
| --- | --- | --- |
| Air | `#F3F4F6` | 页面基底 |
| Air Ice | `#E4ECF4` | 背景右上浅冰蓝 |
| Air Silver | `#F1EEEA` | 背景左侧暖银 |
| Air Mint | `#E3F0EA` | 背景右下薄荷 |
| Ink | `#111114` | 主文字、主按钮、选中底 |
| Titanium | `#63636A` | 次级文字 |
| Titanium 2 | `#9C9CA3` | 元信息、占位 |
| Hairline | `#111114` 7% | 细分隔线/边框 |
| Jade | `#1A9E6F` | 完成/正向 |
| Jade Wash | `#1A9E6F` 12% | 成功浅底、图标井 |
| Amber | `#9A6800` | 待取/演示提示 |
| Ember | `#D9480F` | 错误/删除 |
| Tile | `#F4F4F6` | 卡片内嵌小块 |

课程色板使用 7 组低饱和背景 + 深色 accent：
`E7F1EC/2F7760`、`F7EEE1/91632F`、`E8EEF8/476BA3`、`F4E9EC/9A5E70`、
`ECE8F6/6C5DA5`、`E4F1F0/2E7A7A`、`F3F0E7/857745`。

### 字体

- Android 系统无衬线字体（中文回退 Noto Sans CJK）。
- 页面标题 30sp SemiBold；卡片标题 17sp SemiBold；正文 15sp；说明 13sp；元信息 12sp/11sp。
- 中文不使用等宽字体；只有身份码/取件码等纯 ASCII 内容使用 `FontFamily.Monospace`。
- 代码块/数字不强行用超粗字重；层级靠字号和灰度。

### 形状与空间

- 卡片圆角 26dp，内嵌块 12–18dp，底栏为全胶囊。
- 卡片之间 16dp，屏幕左右 20dp，底部内容为悬浮底栏预留 `navigationBars + 110dp`。
- 卡片有很轻的垂直白→透白渐变和一条顶部亮边，模拟玻璃边缘受光；
  Android 上没有 iOS 的真实折射/模糊，使用半透明渐变 + 1dp 亮边 + 低阴影近似。
- V0.3.0 的底栏在这套近似上进一步加入 Air 蓝/薄荷/暖银的折射场、选中胶囊、按下/拖动时
  抬起的放大镜、轻微色散边缘和跟随速度的拉伸/压缩；交互运动由参考样例移植的弹簧引擎
  驱动，系统关闭动画时回退旧的静态玻璃底栏。细节见
  [`LIQUID_GLASS_TAB_BAR.md`](LIQUID_GLASS_TAB_BAR.md)。
- 所有页面在状态栏下使用 padding；内容可滚动到底栏背后，但底部预留不会遮挡。
- 取件页的标题区固定在滚动容器之外，并先应用状态栏 inset：标题不会被滚动内容顶到
  状态栏/屏幕顶部而出现重叠或裁切；标题只由 `ScreenHeader` 绘制一次。

## 组件实现

| 组件 | 文件 | 说明 |
| --- | --- | --- |
| `HezhiTheme` / `AirBackground` | `ui/theme/Theme.kt` | Material3 颜色、字体、圆角；Air 多处径向渐变背景 |
| `GlassSurface` / `GlassCard` | `ui/Components.kt` | 近白半透明渐变、亮边、26dp 圆角 |
| `GlassIconButton` | `ui/Components.kt` | 42dp 圆形玻璃按钮 |
| `HezhiPrimaryButton` / `HezhiSecondaryButton` | `ui/Components.kt` | 墨色胶囊主按钮 + 白底细描边次级按钮 |
| `TagChip` | `ui/Components.kt` | 筛选/选择胶囊，选中为墨色 |
| `CalloutBox` | `ui/Components.kt` | Info / Success / Warning / Error 提示条 |
| `EmptyStateCard` | `ui/Components.kt` | 空状态留白卡片 |
| `HezhiTextField` | `ui/Components.kt` | 16dp 圆角、白玻璃底、墨色焦点边框 |
| `WeekGridCard` | `ui/screens/TimetableScreen.kt` | 可横向滚动的周课表网格 |
| `WeekNavCard` | `ui/screens/TimetableScreen.kt` | 上一周/下一周、日期范围、回到本周、设置开学日期 |
| `GlassBottomBar` | `ui/HezhiApp.kt` | 旧的四入口静态胶囊底栏；系统关闭动画时的无障碍回退 |
| `HezhiPageTokens` | `ui/theme/HezhiPageTokens.kt` | 全 App 设计变量：页面/卡片/文字/边框/主按钮/禁用按钮颜色，18dp 卡片、12dp 控件、20dp 边距、2dp 阴影 |
| `PickupScreen` | `ui/screens/PickupScreen.kt` | 单页取件：固定标题 +「身份码取件」+ 内嵌 `ExpressScreen`；不再含解析/已保存列表 |
| `LifeScreen` | `ui/screens/LifeScreen.kt` | 生活 Tab：胖乖生活（登录/余额/最近饮水设备/启动）与云运动只读（目标/记录/成绩） |
| `PangguaiClient` | `life/pangguai/` | 胖乖生活协议、会话与设备启动编排（V0.5.0） |
| `YunSportClient` | `life/yunsport/` | 云运动 3.6.x 签名/SM4 解密与只读查询；无 start/split/finish（V0.5.0） |
| `LiquidGlassFloatingTabBar` | `ui/liquidglass/LiquidGlassFloatingTabBar.kt` | 四入口液态玻璃底栏：玻璃层、选中胶囊、拖动放大镜、触觉与语义节点 |
| `LiquidGlassEngine` | `ui/liquidglass/LiquidGlassEngine.kt` | 参考样例的运动引擎移植（弹簧/阻尼、240Hz 子步、5.5s 自动演示时序、smooth 缓动） |
| `PickupCenterActivity` | `ui/PickupCenterActivity.kt` | 平台中心宿主（身份码/快递账号分段）；快递分段已内嵌到取件主页 |
| `PickupThemeTokens` / `PickupCenterTheme` | `com/fengkao/timetable/ui/theme/` | 移植 UI 的深藏青主题与组件 token 适配 |
| `AppleGlassStub` | `com/fengkao/timetable/ui/glass/` | 以 Stringers 细亮边 + 白卡替代参考工程的完整玻璃依赖 |

## 四个 Tab 与二级页面的信息架构

V0.3.2 起四页共用同一页面骨架：根 `Column` 先 `statusBarsPadding()`，标题区固定在滚动
容器之外（20dp 横向边距），内容 `LazyColumn` 占剩余 `weight(1f)` 并滚动；卡片统一
18dp 圆角 / 16dp 内边距 / 2dp 阴影 / 1dp 细边框，主按钮统一 12dp 圆角 / 46dp 高 / 藏青。

1. **课程表**（V0.4.0）：固定标题（校名小标 → 大标题 + 添加/关于圆钮）→ 教务同步卡片
   （登录/同步 + 教务中心入口）→ 今日课程 → 周次导航（含开学日期与周末/晚课显示开关）→
   按周过滤的周课表网格（带日期列头）→ 全部课程明细 → 图片导入 Hero（备用）；所有课程可
   点击进入校正面板。教务同步面板为底部弹窗，含学年/学期选择和校历开关。
   V0.4.2 起本校登录后进入 **专业管理系统查看模式**：同样的固定标题区 + 右上角
   「读取本页」/关闭，主体是官方系统 WebView；提示条引导用户进入
   「排课管理 > 课表 > 学生课表」，读取成功后回到列表视图。
2. **学习通待办**：固定标题 + 刷新/关于 → 未登录时的连接卡片（手机号/密码、网页登录、
   演示）或已登录的个人资料卡 → 提示/错误 → 类型筛选 → 任务卡列表（类型图标、标题、
   课程、时间、状态、执行入口）。
3. **取件码**（V0.3.1 单页）：固定标题（「取件码」+ 关于）→「身份码取件」按钮（V0.5.0 起
   直接打开平台中心第二个 Tab「身份码」）→ 内嵌快递平台的快递内容（运单号/取件码查询、
   五平台包裹、待取件/运输中/已签收分段、短信与通知识别、详情弹窗）。查询命中后出现
   「添加快递 / 暂不添加」，不再自动写入列表；原“本机解析卡片”与“已保存的取件码”列表
   已删除。
4. **生活**（V0.5.0）：固定标题 + 胖乖生活/云运动两个胶囊子页；胖乖生活含短信登录、
   余额、最近饮水设备与二次确认启动；云运动为只读目标/学期记录/汇总/成绩页。
   原本地手动「身份码」页与底部身份码 Tab 已删除。
5. **快递平台中心**：封面式标题 + 关闭圆钮 → “快递 / 身份码 / 快递账号”分段 →
   照搬 nigong-HAUTers 的 `ExpressScreen` / `IdCodeScreen` / `PickupAccountScreen`；
   账号分段 V0.5.0 起有 5 个平台（淘宝、拼多多、京东、顺丰、如意邻里），卡片按 2 行排列；
   抖音商城网页登录已移除。
6. **教务中心**（V0.4.0 二级页面）：固定返回标题 + 成绩/考试/调课消息/空闲教室分段 →
   查询学期卡或空教室筛选卡（周/星期/节次/校区编号）→ 主查询按钮 → 结果卡（成绩统计、
   考试、消息、空教室）；沿用 `HezhiPageTokens` 的卡片/按钮/圆角/描边，不新增独立主题。

## 与 Stringers 原始规范的 Android 适配

- iOS 的 SF Pro / SF Symbols 替换为 Android 系统字体与 Material Rounded 图标。
- iOS 26 真玻璃折射、Metal 着色器和原生 `GlassEffectContainer` 在 Android Compose
  中用半透明渐变、亮边和阴影近似；重点保留“内容层 / 控制层”二分。
- 大标题/卡片圆角/同心圆角、墨色主色、玉绿语义色、胶囊底栏均保留；
  底栏在 V0.3.0 单独移植 Liquid Glass 放大镜/拖动弹簧，见上面的说明；
  中文标题字重使用 SemiBold 而非 Heavy，避免海报感。
- 没有使用 Stringers 的付费墙、推广素材、品牌 Logo 或第三方字体。
- 快递平台内容（`ExpressScreen`）是**有意保留的“原 UI”例外**：从 nigong-HAUTers 整模块
  移植，色彩（藏青 `#174B8E` + 白色卡片）与主 App 的墨色/玉绿并存；V0.3.1 把它的颜色、
  卡片圆角/阴影、内边距收敛到 `HezhiPageTokens` 与 `PickupCenterTheme`，没有重写其
  业务逻辑。
