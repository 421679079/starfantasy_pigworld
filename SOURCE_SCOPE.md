# 0.3.1-fix 公开源码范围

- `src/main/java` 收录发行版本的正式 Java 实现，包括服务端逻辑、客户端渲染、网络消息、Mixin 和可选模组集成。
- `src/main/resources/data` 收录世界生成定义、群系、配方、标签、进度和战利品等 JSON。建筑的生成逻辑、候选位置与模板 ID 可在这里及 Java 源码中追踪；具体方块布局保留在发行包的 NBT 模板中。
- `src/main/resources/config_defaults` 和 `default_configs` 收录模组提供的默认配置。Forge 配置项的默认值也可在相应 Java 类中找到。
- 游戏译名、方块状态、粒子和音效事件定义可在 `src/main/resources/assets/starfantasy_pigworld` 中查找。

Pig Bin 的原始 MIT 声明见 [LICENSE-pig-bin.txt](src/main/resources/META-INF/LICENSE-pig-bin.txt)，物理库 JBox2D 的声明见 [jbox2d.txt](src/main/resources/META-INF/licenses/jbox2d.txt)。完整发行包另附标题字体的授权声明。
