本次更新修复创造模式下，普通中键拾取展示框物品时丢失药水箭效果和玩家头颅资料的问题。普通展示框和发光展示框均适用。

### 选择下载文件

| Minecraft Java 版 | 模组文件 | 构建使用的 Fabric API | 可选 MaLiLib |
| --- | --- | --- | --- |
| 26.3 | [picktweak-1.0.9-mc26.3.jar](https://github.com/HeCUana/Pick-Tweak/releases/download/v1.0.9/picktweak-1.0.9-mc26.3.jar) | 0.165.2+26.3 | 0.30.2 |
| 26.4、26.4.1 | [picktweak-1.0.9-mc26.4.jar](https://github.com/HeCUana/Pick-Tweak/releases/download/v1.0.9/picktweak-1.0.9-mc26.4.jar) | 0.170.1+26.4.1 | 0.31.2 |

请使用 Java 25、Fabric Loader 0.20.1 或更高版本和对应的 Fabric API。只安装表中匹配游戏版本的一个 JAR，移除旧版和测试版。单人游戏只需更新客户端，多人游戏请同步更新服务端。

### 创造模式修复

- **药水箭**：普通中键保留药水内容及持续时间倍率，可区分普通、延长和强化效果。
- **玩家头颅**：保留原物品已有的玩家资料，包括 UUID、名称和皮肤纹理。仅有 UUID 时保留该 UUID，皮肤显示仍取决于游戏能否解析资料。
- 普通中键仍会去除额外的自定义名称等数据。Alt + 中键复制框内完整物品，Ctrl + 中键拾取展示框实体。服务端关闭 `allowIncludeData` 时仍遵守原限制。

### 验证与范围

26.3、26.4、26.4.1 均运行了自动化冒烟测试，以及五组药水箭和两组头颅的组件与背包测试。覆盖首次拾取、重复匹配、Alt 完整复制和禁用数据复制。尚未在游戏内验证偶发首次显示异常。生存模式和锻造模板逻辑未修改。

### 源码

附件中的 `-sources.jar` 仅供开发使用。GitHub 自动生成的源码归档对应 26.3 标签。[26.4 系列完整源码](https://github.com/HeCUana/Pick-Tweak/tree/c0eb2766331db5410bc338c3bdeaea3254e236ee) 单独维护。
