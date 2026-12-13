# MonoPyro 前置依赖

项目基于 Java 21、Minecraft 1.21.1 与 NeoForge `21.1.251` 构建。`core` 模块使用内置的 GLSL 330 GPU 实例化粒子管线，**无需任何第三方渲染前置**。

## 管理员控台前置（`lib/client/`）

仅编译和运行 `console`（`MonoPyro Console`）需要以下四个客户端前置文件：

- `arclib-1.21.1-neoforge-1.0.0.jar`
- `arclib-3d-1.21.1-neoforge-1.0.0.jar`
- `arcworld-1.21.1-neoforge-1.0.0.jar`
- `shader-transformer-1.21.1-neoforge-0.1.0-SNAPSHOT.jar`

上游项目为 [ArcLib](https://github.com/squi2rel/ArcLib) 和 [ArcWorld](https://github.com/squi2rel/ArcWorld)。若客户端已随 MonoKit Console 安装了相同的四个组件，直接共用即可，每个模组 ID 只保留一份。
