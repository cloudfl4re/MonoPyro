# MonoPyro

![Version](https://img.shields.io/badge/version-1.0.0-18181b?style=flat-square)
![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-2e7d32?style=flat-square)
![NeoForge](https://img.shields.io/badge/NeoForge-21.1.251-d97706?style=flat-square)
![Java](https://img.shields.io/badge/Java-21-b45309?style=flat-square)
[![License](https://img.shields.io/badge/License-GPL--3.0-1d4ed8?style=flat-square)](LICENSE)

Minecraft Java 1.21.1 的舞台喷火、喷烟与烟花特效模组，配套原生 GLSL 330 GPU 实例化渲染管线与多人共享游戏内控台。

作者：`cloudfl4re`

---

## 模块组成

| 模块 | 产物文件名 | 安装位置 | 说明 |
| --- | --- | --- | --- |
| 核心模组（`core`） | `MonoPyro-1.0.0+mc1.21.1.jar` | 服务端与所有客户端 `mods/` | 注册喷火机、烟花机、喷烟机方块与方块实体，负责分组管理、指令、多人同步与原生 GPU 粒子渲染（零第三方渲染前置） |
| 管理员控台（`console`） | `MonoPyro-Console-1.0.0+mc1.21.1.jar` | 仅管理员客户端 `mods/` | 提供屏幕控台、可移动的多人共享 3D 世界悬浮控台与参数自动保存 |

---

## 功能概览

### 舞台特效设备
- **喷火机（`monopyro:flame_jet`）**：默认沿喷射方向约 6 格、持续 0.4 秒，分层呈现白热芯、翻卷外焰、余火与薄烟，每股独立随机变化。
- **烟花机（`monopyro:firework_launcher`）**：默认升空 32 格、绽放直径 20 格，支持 `random`、`sphere`、`willow`、`ring` 四种绽放形态与自定义主色 / 自动配色。
- **喷烟机（`monopyro:smoke_jet`）**：默认喷出 10 格白烟、中段直径 2.4 格，可独立调节出烟时长（`duration`）、烟柱粗细（`width`）、余雾散烟时间（`dissipation`）以及喷口彩色底光。
- 三种设备均为静音纯视觉特效，不放火、不破坏方块、不造成实体伤害；支持红石上升沿触发（同刻去重）、命令方块与函数编排。

### 原生高性能渲染与光影兼容
- 采用自研原生 GLSL 330 GPU 实例化渲染器（`PyroRenderer` / `PyroPool` / `PyroGpuCache`），预计算粒子纹理与查找表缓存，消除外部粒子库开销与首次加载卡顿。
- 服务端按同游戏刻合并点放并向喷口 192 格内同维度玩家同步种子与时间戳，客户端按 48 / 96 格分档 LOD，内置 14,500 粒子预算与最多 256 段并发序列自动回收。
- 修复原版云层盖过烟雾的层级问题（兼顾流畅 / 华丽 / 极佳画质），并适配 Iris 光影。

### 管理员控台（MonoPyro Console）
- 需要 2 级管理员权限；默认按 **K** 键或执行 `/monopyro console` 打开，也可直接右键任意设备方块快速聚焦定位。
- **顶部状态与多控台栏**：状态指示灯、已选设备摘要、共享控台 `#1–#8` 切换条、设备类型计数标签页、名称/坐标搜索与分组管理条（支持一机多组、每页 4 组翻页与二次确认删除）。
- **虚拟滚动侧边栏与双卡检视区**：左侧虚拟滚动设备列表支持复选框多选、单击聚焦与悬停坐标预览；右侧提供重命名、参数滑块与数值输入、实时垂直高度/朝向预估、HSV 色盘/色相条/`#RRGGBB` 色号与 5 组快捷色块。
- **自动保存与演出触发**：所有合法参数修改自动防抖保存（拖动松手立即保存，切选、齐射或关闭控台前自动刷出），支持**全场试放**与**立即齐射**。
- **多人共享 3D 世界控台**：每维度支持最多 8 块可命名世界控台，支持按住左上标题区拖动定位、锁定位置防误触、移到眼前以及多管理员实时同步与编辑互斥锁。

---

## 安装

### 运行环境
- **Java**：Java 21
- **Minecraft / 加载器**：Minecraft `1.21.1` + NeoForge `21.1.251`（及以上 `21.1.x`）

### 安装位置
- **服务端与普通观众客户端**：仅安装 `MonoPyro-1.0.0+mc1.21.1.jar`，无需额外前置模组。
- **管理员客户端**：在核心包基础上额外安装 `MonoPyro-Console-1.0.0+mc1.21.1.jar` 以及 [lib/client](lib/client) 中的四个 Arc 组件（`ArcLib`、`ArcLib 3D`、`ArcWorld`、`Shader Transformer`）。若已安装 MonoKit Console，直接共用该组 Arc 组件即可。
- **AutoModpack 场景**：管理员本地可常驻 `MonoPyro Console` 与 Arc 组件；未检测到 `monopyro` 核心时控台自动静默休眠，同步核心包并重启后自动启用。

---

## 指令与参数参考

所有指令均需 2 级管理员权限，支持相对坐标、Tab 补全与命令方块（仅作用于当前维度已加载设备）：

```mcfunction
/monopyro console
/monopyro group area "前排" -23 1 0 23 1 0
/monopyro group create cueA
/monopyro group add cueA -23 1 0
/monopyro group remove cueA -23 1 0
/monopyro group delete cueA
/monopyro group list
/monopyro set group "前排" length 10
/monopyro set group "前排" duration 0.6
/monopyro set at -9 1 -7 shape willow
/monopyro set at -9 1 -7 diameter 24
/monopyro set at -9 1 -7 color FFD478
/monopyro set at -9 1 -7 name 左侧一号
/monopyro fire at -9 1 -7
/monopyro fire group 前排 cueA
```

| 参数 | 适用设备 | 范围与说明 |
| --- | --- | --- |
| `length` | 全部 | 喷火 `1–20` 格，喷烟 `2–24` 格，烟花 `8–96` 格（步进 `0.1`） |
| `yaw` | 全部 | `0–360°`（`0` 南、`90` 西、`180` 北、`270` 东，步进 `1`） |
| `tilt` | 全部 | `0–60°`（`0` 为竖直向上，步进 `1`） |
| `duration` | 喷火机、喷烟机 | 喷口工作时长 `0.1–2` 秒（步进 `0.05`） |
| `width` | 喷烟机 | 烟柱中段直径 `0.8–6` 格（步进 `0.1`） |
| `dissipation` | 喷烟机 | 停喷后余雾散去时长 `0.5–3` 秒（步进 `0.05`） |
| `diameter` | 烟花机 | 烟花绽放直径 `4–48` 格（步进 `0.5`） |
| `color` | 全部 | 6 位十六进制 RGB（如 `FFD478` / `#FFD478`），或 `random`（自动配色 / 恢复白烟） |
| `shape` | 烟花机 | `random`、`sphere`、`willow`、`ring` |
| `name` | 全部 | 设备显示名称，最多 32 字符 |

---

## 源码构建

项目内置 Gradle Wrapper，依赖说明见 [lib/README.md](lib/README.md)。确保已安装 Java 21 后在仓库根目录执行：

```powershell
.\gradlew.bat release
```

Linux / macOS：

```bash
./gradlew release
```

构建产物会输出至 `dist/`：
- `dist/MonoPyro-1.0.0+mc1.21.1.jar`
- `dist/MonoPyro-Console-1.0.0+mc1.21.1.jar`

---

## 开源协议

本项目基于 [GNU General Public License v3.0](LICENSE) 开源。
