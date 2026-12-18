# Liquid Glass Floating Tab Bar（原生 Compose 移植）

> 参考样例：<https://stringers.io/motion/code/expo/liquid-glass-floating-tabbar.tsx>
> 录屏：<https://stringers.io/motion/videos/expo/liquid-glass-floating-tabbar.mp4>
> 本地快照：`reference/stringers-motion/liquid-glass-floating-tabbar.tsx`（1553 行，curl 拉取）
> 实现日期：2026-12-17

## 范围和定案

本任务最初按 React Native / Expo 双端项目提出；工作区里没有 Expo 工程。你后来确认目标是
`hezhi-campus-assistant` 这个 **Kotlin + Jetpack Compose Android 原生工程**，并明确“就改
这个 Android 原生工程的悬浮底栏”。因此本次：

- 把参考底栏的运动引擎和视觉语言移植为 Jetpack Compose 原生组件；
- 接入现有四个底部导航（课程表 / 学习 / 取件 / 身份码），不改变页面结构；
- **不引入任何新依赖**。没有加入参考样例中的 `@shopify/react-native-skia`、`reanimated`、
  `react-native-gesture-handler` 或 `expo-haptics`；
- 直接抄/翻译参考里的 SKSL shader 无法在当前工程运行（Android RuntimeShader 是 AGSL，
  且本工程没有 Skia 画面层），所以视觉用 Compose Canvas 的多层半透明折射场、放大镜、
  色散边缘与高光重建；运动参数则逐项数值移植。

参考中的独立 Expo 演示页还包含手机壳、假 feed、页面标题、+ 按钮和 11 个编辑工具栏。
这些属于演示壳，不是学校 App 的业务。本次没有把假 feed/11 个编辑工具搬进产品；
`LiquidGlassEngine` 里保留了对应的加号/抽屉/标题/瓦片弹簧与自动演示事件表，
`LiquidGlassFloatingTabBar(autoDemo = true)` 也可开启参考的 5.5s 自动循环（自动切换选中项），
但产品界面默认 `autoDemo = false`，由手指驱动。

## 改动文件

| 文件 | 内容 |
| --- | --- |
| `ui/liquidglass/LiquidGlassEngine.kt` | 参考 `makeEngine()` / `update()` / `select()` / `fire()` / `dragPos()` / `touch*()` 的 Kotlin 移植 |
| `ui/liquidglass/LiquidGlassFloatingTabBar.kt` | 可复用 Compose 底栏：液体玻璃层、选中胶囊、拖动放大镜、触觉、无障碍语义、降级 |
| `ui/HezhiApp.kt` | 四 Tab 接入新底栏；系统“移除动画”时回退旧 `GlassBottomBar` |
| `test/.../LiquidGlassEngineTest.kt` | 4 项引擎/手势回归 |
| `reference/stringers-motion/` | 拉取的参考源码和来源说明 |

## 逐项保留的运动参数

参考不是 React Native `withSpring`，而是 `useFrameCallback` 内的手写半隐式欧拉弹簧。
`LiquidGlassEngine.update(dt)` 保留了：

- `dt = min(dt, 0.1)`；子步 `n = max(1, ceil(dt * 240))`，`h = dt / n`；
- 每个子步先更新速度、再更新位置；
- 选择弹簧 `stiffness = 230, damping = 22`；
- 拖动/加号操作时的选择弹簧 `420 / 30`；
- 放大镜抬起弹簧 `340 / 27`；
- 加号抽屉开合 `150 / 15`（打开时 `openc = 14.5`，关闭时 `19`）；
- 加号按压 `520 / 30`；
- 标题交叉淡入淡出 `130 / 23`；
- 11 个瓦片的 stagger 弹簧，每个 `420 / 30`；
- 自动循环 `LOOP = 5.5s`、`START_DELAY = 0.5s`，事件表：

  `EV_T = [0.3, 1.66, 2.12, 2.3, 2.7, 2.88, 3.16, 3.28, 4.42, 4.54]`
  `EV_C = [1, 2, 3, 4, 5, 4, 6, 7, 6, 8]`

- 触屏停止自动演示，空闲 `3.5s` 后恢复；
- `smooth(v) = t*t*(3-2t)`（`t = clamp(v,0,1)`）；
- 放大镜尺寸/位置公式保留同样的系数：速度拉伸 `1 + min(0.5, |v|*0.055)`、
  纵向压缩 `1 - min(0.14, |v|*0.014)`、抬起放大 `(1+0.34*lift)` 宽 /
  `(1+0.52*lift)` 高、前导 `clamp(v*0.02,-1,1)*3`、横向放大 `1+0.3*lift`；
- 拖动时选择目标限制在 `[-0.12, 3.12]`，松手取最近 Tab，并触发触觉反馈。

生产底栏只驱动选择/抬起弹簧和自动循环的可见部分，帧循环在弹簧稳定后停止；
`autoDemo = true` 的演示实例保持帧循环以便演示返场。

## 交互与视觉

- 手指在底栏内按下：选中目标立即跟随手指，放大镜抬起；
- 横向拖动：胶囊实时拉伸/压缩，放大镜内以 1.3x 重绘底栏内容并带红/青边缘色散；
- 松手：选中最近的 Tab，触发 `CLOCK_TICK` 轻触觉（调用原 `HapticFeedback`，没有
  `expo-haptics` 依赖），放大镜回落；
- 手指只命中底栏本身。上方 22dp 的“抬起空间”是透明的，不拦截页面滑动/点击；
- 无障碍：四个透明语义节点提供 `Role.Tab`、`selected`、标签和点击动作；
- 系统关闭动画（`ValueAnimator.areAnimatorsEnabled() == false`）时使用原
  `GlassBottomBar` 静态版本，避免只有自定义弹簧还在动。

视觉参数：64dp 高胶囊、6dp 内边距、21dp 图标、10sp 标签；Air 蓝/薄荷/暖银的
半透明折射场；墨色选中文字/图标，钛灰未选中；白色边唇、玻璃高光、镜片阴影和
红/青色散描边。颜色取 `HezhiColors` 体系，不新增色板依赖。

## 验证

- `testDebugUnitTest`：29 项全部通过，其中 `LiquidGlassEngineTest` 4 项，断言了全部
  弹簧/时序常量和事件表、选择弹簧收敛、参考手势数学的最接近 Tab 选择、自动演示与触屏停止行为。
- `assembleRelease`（v0.3.0，versionCode 5）通过；APK v2 签名校验通过。
- **未完成的真机项**：本构建环境没有可用的 adb/模拟器，也不能代替用户安装 APK；因此
  60fps 手感、真实触觉反馈、系统字体缩放下的标签排布、以及“移除动画”开关的真机回退
  仍需安装后在手机上确认。本文不把单测当作 60fps/视觉真机结论。
- 后续若拿到真机反馈，最可能需要微调的是底栏高度、标签字号和玻璃对比度；运动参数的
  源码位置在 `LiquidGlassEngine.kt` 顶部，和参考文件一一对应。
