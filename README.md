# Pick Tweak

**Pick Tweak 是一款为 Minecraft Java 版设计的 Fabric 模组，扩展了鼠标中键的「拾取方块」功能。** 你可以站在原地，把准星对准远处的方块、生物或展示框，按一下中键，直接在快捷栏里选中对应的物品。拾取距离可以在配置中调整。

比如，你正在给一座建筑补屋顶，想沿用屋檐上的楼梯。对准那段楼梯按 **中键**，就能选中同种楼梯。如果还想复制它的朝向、正放或倒放等状态，在创造模式下按 **Alt + 中键**，这些状态就会保存在拿到的楼梯物品里。

**创造模式**下，即使背包里没有目标物品，也能直接获得副本。**生存模式**下，默认只会从背包中查找并切换到已有物品。对着展示框拾取时，框里的原物品会留在原处。

## 还可以用它做什么？

| 游戏场景 | 操作与结果 |
| --- | --- |
| 在创造模式下复制展示框里的药水箭 | 对准展示框按 **中键**，拿到相同药效的箭。换成玩家头颅，也能保留原有的玩家资料。 |
| 在创造模式下复制写好文字的告示牌 | 对准告示牌按 **Ctrl + 中键**，拿到带原有文字数据的告示牌，方便重复放置。 |
| 写命令时不知道方块的英文 ID | 对准石砖按 **V**，默认会将 `minecraft:stone_bricks` 复制到剪贴板，可以直接粘贴进命令。 |
| 在生存模式下挖矿时需要换工具 | 对准矿石按 **G**，模组会从背包里挑选合适的镐，并切换到手上。 |

多人游戏中，远距离拾取和复制物品数据需要服务端也安装 Pick Tweak，并允许相应功能。安装 MaLiLib 后，按 **K** 可以调整拾取距离、修改快捷键或锁定快捷栏槽位。

## 下载与安装

**[最新发布 v1.0.9](https://github.com/HeCUana/Pick-Tweak/releases/tag/v1.0.9)** · Fabric · Java 25 · Fabric Loader 0.20.1 或更高版本

按游戏版本选择一个 JAR。26.4 和 26.4.1 共用同一个文件。26.3 使用独立文件。

| Minecraft | 下载模组 | 测试使用的 Fabric API | MaLiLib（可选） | Mod Menu（可选） |
| --- | --- | --- | --- | --- |
| 26.3 | [picktweak-1.0.9-mc26.3.jar](https://github.com/HeCUana/Pick-Tweak/releases/download/v1.0.9/picktweak-1.0.9-mc26.3.jar) | 0.165.2+26.3 | 0.30.2 | 21.0.0 |
| 26.4、26.4.1 | [picktweak-1.0.9-mc26.4.jar](https://github.com/HeCUana/Pick-Tweak/releases/download/v1.0.9/picktweak-1.0.9-mc26.4.jar) | 0.170.1+26.4.1 | 0.31.2 | 22.0.0-rc.3 |

1. 安装 Fabric Loader 和对应版本的 Fabric API。
2. 删除旧版和测试版 Pick Tweak，把上表中匹配的 JAR 放进 `mods`。带 `-sources.jar` 的文件仅供开发使用。
3. 单人游戏只需安装在客户端。多人游戏请在客户端和服务端安装对应版本，才能使用远距离拾取等扩展功能。
4. 需要修改配置或热键时，在客户端安装 MaLiLib。另装 Mod Menu 后可以从模组列表进入配置面板。

如果服务器没有安装 Pick Tweak，中键拾取按原版处理。客户端仍可复制 ID，也能按配置复制 NBT 和方块状态。拾取太阳、月亮及使用 `/pbp` 命令需要服务端支持。

## v1.0.9 · 创造模式展示框拾取

对准装有物品的普通展示框或发光展示框，按下中键即可取出物品的副本。服务端默认允许携带数据（`allowIncludeData = true`）。

| 操作 | 拾取结果 |
| --- | --- |
| 中键 | 取框内物品。药水箭保留药水效果和持续时间倍率，玩家头颅保留已有的 UUID、名称和皮肤资料。自定义物品名等额外数据会被移除。 |
| Alt + 中键 | 取框内物品的完整副本，保留自定义名称、附魔等组件。 |
| Ctrl + 中键 | 取展示框本身，保留框内物品、旋转等实体数据。 |

如果头颅只有 UUID，皮肤能否显示仍取决于游戏能否解析该玩家资料。服务端关闭 `allowIncludeData` 后，拾取时不会保留上述附加数据。本次修复仅针对创造模式，生存模式和锻造模板的拾取逻辑保持不变。

## 默认快捷键

在游戏的「控制」中调整原版拾取键。安装 MaLiLib 后，可在 **K → 热键** 中修改模组快捷键。

| 操作 | 作用 |
| --- | --- |
| 中键 | 拾取方块或实体。支持头颅的生物可优先取得头颅，其他目标按类型取得刷怪蛋或对应物品。 |
| Ctrl + 中键 | 携带方块实体或实体数据。开启 `blockPickerCopyNbt` 后还会把 NBT 复制到剪贴板。 |
| Alt + 中键 | 携带方块状态，如朝向、上下半部。默认将状态文本复制到剪贴板，可用 `blockPickerCopyState` 关闭。 |
| Ctrl + Alt + 中键 | 同时携带方块实体 NBT 和方块状态。 |
| V | 显示目标 ID，按配置复制到剪贴板。按住 Ctrl 可临时切换 NBT 输出。 |
| G | 根据方块选择工具，或根据实体选择武器。 |
| K | 打开 MaLiLib 配置面板。 |
| 聊天框内 Ctrl + 数字键 | 将对应槽位的物品 ID 插入输入框。 |

复制 NBT 和状态的聊天提示默认关闭。可在「区块拾取」里开启 `blockPickerCopyNbtChatFeedback` 和 `blockPickerCopyStateChatFeedback`。

## 特殊目标与背包

- **流体**：默认关闭流体拾取，水面不会遮挡水中的可拾取生物。创造模式开启 `blockPickerPickFluids` 后，可拾取水桶、岩浆桶和粉雪桶。生存模式还需服务端允许 `pickFluids`，默认只能切换到背包中已有的桶。
- **工具与容器**：优先使用背包里可直接使用的工具。开启容器搜索后，如果合适的工具只在潜影盒或收纳袋内，会提示容器所在槽位。
- **快捷栏锁定**：拾取会避开锁定槽位。连接不支持槽位锁定的旧版 Pick Tweak 服务端时，启用锁定会取消扩展拾取。
- **火与下落方块**：火和灵魂火对应打火石，下落中的方块对应落地后的方块物品。
- **刷怪笼**：普通刷怪笼和试炼刷怪笼可携带方块实体数据，受 `allowIncludeData` 限制。
- **太阳与月亮**：默认取得光源方块。主手或副手持有光源方块时，每次拾取将亮度提高一级，15 后回到 0。
- **玩家**：直接拾取玩家时会尝试生成带有对应皮肤资料的头颅。

## 与 Axiom 共存

Axiom 也会往中键拾取里加自己的逻辑（编辑器拾取、builder 工具、`INFINITE_REACH`）。Pick Tweak 不跟它抢同一个注入点：Axiom 明确要接管这次中键时，我们让开。面板「区块拾取 → 与 Axiom 共存方式」里有两项：

- 让位（默认）：Axiom 的 builder 工具、编辑器和无限距离优先，剩下的我们接管
- 覆盖：除了编辑器模式，其他都我们接管

没装 Axiom 时这项不生效。

## 创造模式物品栏

开注入以后，按互斥附魔方案生成的满附魔装备会始终放进「管理员用品」标签页（`minecraft:op_blocks`）。`creativeTab` 配的是额外追加的标签页，跟管理员用品一样就自动去重。

- 武器（`creativeInjectWeapons`）：剑（锋利、亡灵杀手、节肢杀手，各带两个版本，一个有火焰附加，一个是刷怪场用的无火焰）、斧、矛（带突进 III）、重锤（致密、破甲、亡灵杀手、节肢杀手，加风爆 III）、弓（经验修补 / 无限）、弩（多重射击 / 穿透）、三叉戟（忠诚 + 引雷 / 激流）
- 工具（`creativeInjectTools`）：镐、斧、锹、锄（时运 III 和精准采集 I 各一套）、剪刀（加效率 V）、钓鱼竿（海之眷顾 III + 诱饵 III）、打火石
- 盔甲和其他（`creativeInjectArmor`，默认开）：头盔、胸甲、护腿、靴子各给四种保护一套（靴子再分深海探索者 III 和冰霜行者 II 两种）、盾牌、鞘翅

基础物品优先用客户端 `toolSpecs` 里的预设；没有预设的用内置最佳物品（矛给钻石矛，盔甲给下界合金）。注入只影响客户端看到的创造物品栏。

## 命令

| 命令 | 作用 |
|---|---|
| `/pbp reload` | 重新读自定义映射。服务端装了本模组就由服务端重载，默认要 OP（`requireOpForReload`）；服务端没装时命令不可用 |
| `/pbp give tool <类型>` | 让服务端发一件满附魔工具。默认要 OP（`requireOpForGive`），还要 `allowClientGive = true` |
| `/pbp give weapon <类型>` | 同上，发武器 |

工具类型：`pickaxe`、`axe`、`shovel`、`hoe`、`sword`、`shears`、`bucket`、`fishing_rod`、`brush`；武器类型：`sword`、`axe`、`bow`、`crossbow`、`trident`、`mace`。

上述命令都要服务端装了本模组。服务端没装时命令不可用，会静默返回，不写提示，也不在本地生成物品。服务端装了但请求被拒（`allowClientGive` 关着或者不是 OP），会有提示。

## 配置

| 文件 | 位置 | 内容 |
|---|---|---|
| `picktweak.json` | 客户端 | 全部客户端设置（含流体 / 光源开关），在 MaLiLib 面板（K 键）里编辑；没装 MaLiLib 时用默认值 |
| `picktweak-server.json` | 服务端 | 最大拾取距离、NBT / 状态开关、是否允许客户端发物品、生存模式是否发放、限流、附魔等级上限、流体拾取（默认关）、太阳 / 月亮物品（默认光源方块）、工具 / 武器物品表 |
| `picktweak-overrides.json` | 两端（各自读取） | 自定义映射：`方块 / 实体 -> 物品`；值支持 ID、`ID[组件=JSON]`、完整物品 JSON / SNBT（含 NBT），缺失时自动写入模板 |

旧版本的 `pickblockpro-server.json` / `pickblockpro-overrides.json` 会在首次启动时自动迁移读取，并写出新的文件名。

## 服务端安全默认值

以下选项位于 `config/picktweak-server.json`。

- `allowClientGive = false`：默认拒绝客户端发来的工具 / 武器发放请求
- `giveInSurvival = false`：生存模式不凭空发新物品，只切到背包里已有的同类物品
- GiveTool 和 reload 默认要 OP：`requireOpForGive` / `requireOpForReload` 默认 `true`，非 OP 的请求会被拒绝
- 每玩家限流 `rateLimitPerSecond` 默认 `20`，可配 1~200；超出速率时拒绝请求，开启拾取反馈后会显示提示
- 最大拾取距离 `maxPickDistance` / `maxEntityPickDistance` 默认 100，可配 1~512；附魔等级上限 `maxEnchantLevel` 默认 255，这些都能改

单人创造模式下，G 键可以在本地生成工具或武器。多人服务器仍按服务端权限处理发放请求。

## 源码与构建

使用 JDK 25。请先切换到对应分支，再运行 Gradle。GitHub 的 `v1.0.9` 标签及自动生成的 Source code 压缩包对应 26.3。

| 游戏版本 | 源码分支 | 切换命令 |
| --- | --- | --- |
| 26.3 | [fix/pick-behavior-26-3](https://github.com/HeCUana/Pick-Tweak/tree/fix/pick-behavior-26-3) | `git switch fix/pick-behavior-26-3` |
| 26.4、26.4.1 | [port/26-4](https://github.com/HeCUana/Pick-Tweak/tree/port/26-4) | `git switch port/26-4` |

**当前 `main` 分支的代码版本为 1.0.7。** 上文介绍的是已发布的 v1.0.9。构建 v1.0.9 请使用上表中的版本分支。

```bash
# Linux / macOS
bash gradlew clean smoke build
bash gradlew frameTest
```

```powershell
# Windows PowerShell
.\gradlew.bat clean smoke build
.\gradlew.bat frameTest
```

构建产物位于 `build/libs/`。两个分支本地构建的文件都叫 `picktweak-1.0.9.jar`，发布时会在文件名中标注游戏版本。运行 `frameTest` 前请先完成构建。

## 许可

[MIT](LICENSE)
