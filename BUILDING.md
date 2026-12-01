# 编译检查

使用 JDK 17 和 Gradle 8.5，在仓库根目录执行：

```sh
gradle classes
```

首次执行需要联网下载 Minecraft、Forge、Mixin 和编译依赖。任务会编译正式 Java 源码、生成 Mixin 引用映射，并处理公开的资源文件。Curios 和 Jade 是可选的游戏集成，Gradle 会为相应代码获取编译依赖。

要在游戏里复现模型、界面、声音或建筑摆放问题，请使用对应版本的发行 JAR。
