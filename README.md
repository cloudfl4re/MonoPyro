# MonoPyro

![Version](https://img.shields.io/badge/version-1.1.0-18181b?style=flat-square)
![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-2e7d32?style=flat-square)
![NeoForge](https://img.shields.io/badge/NeoForge-21.1.251-d97706?style=flat-square)
![Java](https://img.shields.io/badge/Java-21-b45309?style=flat-square)
[![License](https://img.shields.io/badge/License-GPL--3.0-1d4ed8?style=flat-square)](LICENSE)

Minecraft Java 1.21.1 的舞台特效模组，提供单头与三头喷火、冷火花、喷烟、烟花和彩带六类设备，配套原生 GLSL 330 GPU 实例化渲染管线、多人共享游戏内控台与 MonoKit 联动桥接。

作者：`cloudfl4re`

---

## 模块组成

| 模块 | 产物文件名 | 安装位置 | 说明 |
| --- | --- | --- | --- |
| 核心模组（`core`） | `MonoPyro-1.1.0+mc1.21.1.jar` | 服务端与所有客户端 `mods/` | 注册六类设备方块与方块实体，负责舞台绑定、分组管理、指令、多人同步、内置 MonoKit 桥接（`MonoPyroBridge`）与原生 GPU 粒子渲染（零第三方渲染前置） |
| 管理员控台（`console`） | `MonoPyro-Console-1.1.0+mc1.21.1.jar` | 仅管理员客户端 `mods/` | 提供屏幕控台、可移动的多人共享 3D 世界悬浮控台与参数自动保存 |

---

## 功能概览

### 舞台特效设备
- **喷火机（`monopyro:flame_jet`）**：默认沿喷射方向喷出约 6 格，持续 0.4 秒。火焰固定为橙色，保留白热芯、翻卷外焰、余火与薄烟。旧存档中设置的火焰颜色会被忽略。
- **三头喷火机（`monopyro:triple_flame_jet`）**：同步喷出三股橙色火柱。默认每股长 6 格、持续 0.4 秒，两侧喷头各偏离中轴 32°，可调节扇面张角和火光强度。
- **冷火花机（`monopyro:spark_fountain`）**：默认喷射 5 格、持续 1 秒。喷口亮白，细长火花在顶部向外散开，带着短尾迹落下。可调整火花密度、底光和主色，点击“经典金白”恢复默认配色。
- **烟花机（`monopyro:firework_launcher`）**：默认沿发射方向飞行 32 格、绽放直径 20 格，支持 `random`、`sphere`、`willow`、`ring` 四种绽放形态与自定义主色 / 自动配色。
- **喷烟机（`monopyro:smoke_jet`）**：默认喷出 10 格白烟、中段直径 2.4 格，可独立调节出烟时长（`duration`）、烟柱粗细（`width`）、余雾散烟时间（`dissipation`）以及喷口彩色底光。
- **彩带机（`monopyro:confetti_cannon`）**：默认喷射距离 12 格，扩散角 28 度，单次喷射 0.35 秒。长彩带和彩纸片随气流冲出，在空中翻转飘落，默认飘落时长 7 秒。落地后单独计时，默认停留约 8 秒，最后逐渐淡出。可选择缤纷多彩或自定义主色。起喷时随机播放两段气动爆裂声之一，持续喷射时循环播放气流与纸带摩擦声，停喷时可听到阀门泄压声。
- **实录与程序化音效**：喷火声取自 YannSauvin 的 [Hot air balloon burner](https://freesound.org/people/YannSauvin/sounds/778358/)（[CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/)），两个起喷片段随机播放，持续喷射时循环燃烧声，停喷后逐渐淡出。喷烟保留独立的起喷、循环与收尾声。烟花发射时随机播放 3 段实录混音中的一段，升空过程静音，绽放时随机播放 4 段绽放声中的一段；声音按距离衰减，跟随主音量与方块音量，密集齐射时合并邻近声源。详见[烟花录音来源](docs/firework-audio.md)。
- 绑定舞台后，红石上升沿、命令方块、函数和控台都能触发音画效果，同一设备同刻点放只计一次。设备不放火、不破坏方块、不造成实体伤害。

### 首次绑定舞台

1. 按 **K** 打开控台，点击 **未绑定舞台 · 去绑定**。创建舞台后，尚未绑定的控台会自动绑定。已有舞台可直接点对应行的 **绑定**。
2. 点击该舞台的 **绑定工具**，领取专属的烟火舞台绑定器（`monopyro:pyro_binder`）。也可以执行 `/monopyro stage binder <舞台>` 领取。
3. 手持绑定器右键设备即可绑定或转移到该舞台，潜行右键可解绑。六类设备均须先绑定有效舞台，才能调参、加入分组和发射。批量操作中若有未绑定的目标，整次操作会被取消。

**解绑控台**只清除当前控台的舞台和选择。删除舞台会停止该舞台的演出，解除关联控台和已加载设备的绑定。与 MonoKit 桥接时，两端同步舞台目录。

### 安装和瞄准

点击方块顶面可将设备正立放置，点击侧面可让设备沿墙面法线水平向外喷射，点击底面可倒挂朝下喷射。正立和倒挂时设备朝向放置者。地面彩带机初始倾角为 45°，其余地面设备均为 0°。

参数台的第一排预设同时调整安装方式和倾角。第二排只调整水平朝向，南、西、北、东分别对应 0°、90°、180°、270°。六类设备的模型和喷口共同随方位角和倾角连续转动，支持输入小数角度。倾角从竖直向上开始计算，90° 为水平，180° 为竖直向下。斜向喷射时读数显示相对喷口的升高或下降距离。

### 原生高性能渲染与光影兼容
- 采用自研原生 GLSL 330 GPU 实例化渲染器（`PyroRenderer` / `PyroPool` / `PyroGpuCache`），预计算粒子纹理与查找表缓存，消除外部粒子库开销与首次加载卡顿。
- 服务端按同游戏刻合并点放并向喷口 192 格内同维度玩家同步种子与时间戳，客户端按 48 / 96 格分档 LOD，内置 14,500 粒子预算与最多 256 段并发序列自动回收。
- 修复原版云层盖过烟雾的层级问题（兼顾流畅 / 华丽 / 极佳画质），并适配 Iris 光影。
- 喷火时，火柱周围的可见地面、墙面和人物会被橙色火光照亮，停喷后逐渐变暗。受光由客户端渲染，不写入方块光照，不影响刷怪。
- 喷烟机在烟柱和余雾范围内进行三维密度采样。雾气沿喷射方向翻卷，接触地面和墙面时按场景深度裁切。近景最多同时绘制 32 个雾体和 48 处火光，远处逐渐切回粒子。无法读取场景深度时保留粒子，跳过依赖深度的受光和体积采样。
- 彩带和彩纸片使用分成 8 段的三维网格。顶点着色器沿带身弯曲、扭转网格，片元着色器根据正反面和环境亮度呈现金属箔高光与哑光纸面。彩带接触墙壁或天花板时会反弹，落在方块顶面时会铺平。挖掉支撑方块后彩带继续下落。粒子接近上限时优先回收已落地的彩带，给新发射的效果腾出空间。

### 管理员控台（MonoPyro Console）
- 需要 2 级管理员权限；默认按 **K** 键或执行 `/monopyro console` 打开，也可直接右键任意设备方块快速聚焦定位。
- **参数台**支持按类型筛选、搜索、多选、分组、重命名、数值输入和滑块。烟花、冷火花、彩带的主色和喷烟底光支持 HSV 调色。混选时只显示共有参数。合法修改自动保存；右键设备直达此页，持续喷射时调整方向、长度或强度会平滑生效。
- **流动与连发参数**位于参数台右上角。各类型分别保存流动速度（0.5–20 档/秒，默认 4）和轮间隔（0.05–10 秒，默认 0.5）。烟花连发间隔为 0.25–10 秒，默认 1 秒。
- **操作台**和**流动与连发参数**从左到右均为喷火、三头喷火、冷火花、喷烟、烟花、彩带六列。每列控制当前舞台跨维度已加载的同类型设备，参数台的多选和搜索不会限制发射范围。操作单个设备或指定分组时可用 `fire at` 和 `fire group` 指令。
- **多人共享 3D 世界控台**：每维度支持最多 8 块可命名世界控台，支持按住左上标题区拖动定位、锁定位置防误触、移到眼前以及多管理员实时同步与编辑互斥锁。

[操作台界面](docs/operator.png) · [喷火参数台](docs/flame-parameters.png) · [喷烟参数台](docs/parameters.png) · [火光和体积雾近景](docs/stage-light.png) · [控台文案规范](docs/console-copy.md)

| 操作 | 效果 |
| --- | --- |
| 发射 | 同类型设备按各自保存的参数发射一次 |
| 持续喷火、三头持续喷火、持续喷火花、持续喷烟、连续发射、持续喷彩带 | 烟花按连发间隔发射，其余五类设备保持喷射。再按一次停下 |
| 正向、反向、扩散、汇聚 | 根据设备的空间排列逐档发射。同档一起触发，扩散从中央开始，汇聚从两端开始 |
| 循环 | 默认关闭。开启后按轮间隔重复流动，关闭后完成当前轮 |
| 停止、全部停止 | 立即取消该列或全部列的后续动作，已发出的烟花、火花、余焰和余雾自然结束，彩带继续飘落 |

同列的新动作会接管先前的模式，其他列继续运行。切页、收起控台或管理员离线不会停演。请在离场前按需点击**全部停止**。某类设备全部卸载时对应列停止，世界卸载或服务器重启后所有列恢复待机。演出不会强制加载区块。

### 与 MonoKit / MonoKit-Console 联动
- 同服安装 **MonoKit** 服务端插件时自动通过 `MonoPyroBridge` 桥接，无需额外配置。
- 两端双向同步舞台目录（创建、重命名、删除舞台自动同步）。
- 可在桌面控制台（`monokit-console`）远程调节烟火参数、单次点放、按住持续喷射、操控六列通道模式与节奏/连发参数、重命名/分组及发放烟火绑定器；也可在桌面端预编译演出时间轴编排烟火轨，上传至 MonoKit 插件由服务端按 tick 同步驱动。
- **安全边界**：安装方式（`mount`）与喷射方向（`yaw` / `tilt`）在远程控台与 MCP 侧锁定只读防误触，仅允许在游戏内修改。

---

## 安装

### 运行环境
- **Java**：Java 21
- **Minecraft / 加载器**：Minecraft `1.21.1` + NeoForge `21.1.251`（及以上 `21.1.x`）

### 安装位置
- **服务端与普通观众客户端**：仅安装 `MonoPyro-1.1.0+mc1.21.1.jar`，无需额外前置模组。
- **管理员客户端**：在核心包基础上额外安装 `MonoPyro-Console-1.1.0+mc1.21.1.jar` 以及 [lib/client](lib/client) 中的四个 Arc 组件（`ArcLib`、`ArcLib 3D`、`ArcWorld`、`Shader Transformer`）。若已安装 `MonoKit-Console 1.1.0+`（已通过 Jar-in-Jar 内置这四个组件），直接共用即可，无需重复放置。
- **AutoModpack 场景**：管理员本地可常驻 `MonoPyro Console` 与 Arc 组件；未检测到 `monopyro` 核心时控台自动静默休眠，同步核心包并重启后自动启用。
- **升级提示**：核心网络协议当前为版本 **6**（对应 `1.1.0`）。升级时须同时替换服务端和全部客户端的 `MonoPyro` 核心包，管理员客户端另需同步替换 `MonoPyro-Console` 控台包。旧存档保留原有参数和筛选编号，缺失的安装方式按地面处理，彩带落地停留默认 8 秒。

---

## 指令与参数参考

所有指令均需 2 级管理员权限，支持相对坐标、Tab 补全与命令方块。舞台目录跨维度共享，按坐标或分组操作的设备须在当前维度加载。

```mcfunction
# 控台与舞台管理
/monopyro console
/monopyro stage list
/monopyro stage create "主舞台"
/monopyro stage rename "主舞台" "一号主舞台"
/monopyro stage delete "一号主舞台"
/monopyro stage binder "主舞台" [玩家]
/monopyro stage bind "主舞台" -23 1 0
/monopyro stage unbind -23 1 0

# 分组管理
/monopyro group list
/monopyro group create cueA
/monopyro group delete cueA
/monopyro group add cueA -23 1 0
/monopyro group remove cueA -23 1 0
/monopyro group area "前排" -23 1 0 23 1 0

# 参数设置与发射
/monopyro set group "前排" length 10
/monopyro set group "前排" duration 0.6
/monopyro set group "前排" light 125
/monopyro set at -21 1 -3 density 80
/monopyro set at -9 1 -7 shape willow
/monopyro set at -9 1 -7 diameter 24
/monopyro set at -9 1 -7 color FFD478
/monopyro set at -9 1 -7 name 左侧一号
/monopyro fire at -9 1 -7
/monopyro fire group 前排 cueA
```

在 `-6 12 -3` 的天花板下放置彩带机并绑定舞台后，可用以下命令让它朝西斜下喷射，加宽喷洒范围、延长飘落及停留时间并试放一次：

```mcfunction
/monopyro set at -6 12 -3 mount ceiling
/monopyro set at -6 12 -3 tilt 135
/monopyro set at -6 12 -3 yaw 90
/monopyro set at -6 12 -3 spread 45
/monopyro set at -6 12 -3 fall 9
/monopyro set at -6 12 -3 linger 12
/monopyro set at -6 12 -3 color random
/monopyro fire at -6 12 -3
```

| 参数 | 适用设备 | 范围与说明 |
| --- | --- | --- |
| `length` | 全部 | 单头和三头喷火 `1–20` 格，冷火花 `1–12` 格，喷烟 `2–24` 格，烟花 `8–96` 格，彩带 `3–32` 格（步进 `0.1`） |
| `mount` | 全部 | `floor` 地面、`wall` 墙面、`ceiling` 天花板。指令单独改变安装方式，喷射方向由 `yaw` 和 `tilt` 控制 |
| `yaw` | 全部 | `0–360°`（`0` 南、`90` 西、`180` 北、`270` 东，滑块步进 `0.01°`） |
| `tilt` | 全部 | `0–180°`（`0` 竖直向上、`90` 水平、`180` 竖直向下，滑块步进 `0.01°`） |
| `duration` | 除烟花机外的所有设备 | 单次发射和流动时喷口工作时长 `0.1–2` 秒（步进 `0.05`） |
| `width` | 喷烟机 | 烟柱中段直径 `0.8–6` 格（步进 `0.1`） |
| `dissipation` | 喷烟机 | 停喷后余雾散去时长 `0.5–3` 秒（步进 `0.05`） |
| `light` | 喷火机、三头喷火机、冷火花机 | 周围受光强度 `0–200`%，火焰默认 `100`%，冷火花默认 `80`%，步进 `5` |
| `density` | 喷烟机、彩带机、冷火花机 | 烟雾浓度、彩带和彩纸片的喷出量或火花密度 `0–200`%，默认 `100`%，步进 `5` |
| `spread` | 彩带机、三头喷火机 | `10–60°`，彩带扩散角默认 `28°`，三头喷火机两侧喷头各自与中轴的夹角默认 `32°`，步进 `1°` |
| `fall` | 彩带机 | 空中飘落时长 `3–12` 秒，默认 `7`，步进 `0.5` |
| `linger` | 彩带机 | 落地停留 `0–30` 秒，默认 `8`，步进 `0.5`。各条彩带的实际时长略有差异，最短约 `0.6` 秒，包含淡出时间 |
| `diameter` | 烟花机 | 烟花绽放直径 `4–48` 格（步进 `0.5`） |
| `color` | 烟花机、喷烟机、彩带机、冷火花机 | 6 位十六进制 RGB（如 `FFD478` / `#FFD478`），或 `random`（自动配色 / 恢复白烟 / 缤纷多彩 / 经典金白） |
| `shape` | 烟花机 | `random`、`sphere`、`willow`、`ring` |
| `name` | 全部 | 设备显示名称，最多 32 字符 |

---

## 源码构建

项目内置 Gradle Wrapper，依赖说明见 [lib/README.md](lib/README.md)。确保已安装 Java 21 后在仓库根目录执行：

```powershell
# Windows
.\gradlew.bat release
```

```bash
# Linux / macOS
./gradlew release
```

构建产物会输出至 `dist/`：
- `dist/MonoPyro-1.1.0+mc1.21.1.jar`
- `dist/MonoPyro-Console-1.1.0+mc1.21.1.jar`

开发环境调试运行：
- 启动测试服务端：`./gradlew runServer`
- 启动测试客户端：`./gradlew runClient`（支持 `-Pjoin=<地址>`、`-Pworld=<存档名>`、`-Pplayer=<玩家名>` 参数）

---

## 开源协议

本项目基于 [GNU General Public License v3.0](LICENSE) 开源。
