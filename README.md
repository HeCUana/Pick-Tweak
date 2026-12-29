# Pick Tweak

当前版本 **1.0.9**，对应 Minecraft 26.4.x / Fabric。

这个模组围绕中键拾取做文章。隔着距离就能拾方块和实体；按 Ctrl 时把实体数据或方块实体 NBT 写进物品，按 Alt 时写方块状态。V 键复制目标 ID，G 键帮你挑工具或武器。另外几件小事也顺手做了：火给打火石，刷怪笼带上 NBT，下落中的方块给落地后的方块，瞄太阳或月亮时循环光源等级。拾取结果由服务端算，客户端可以选装 MaLiLib 来开配置面板和改键。

## 依赖

- Minecraft 26.4.x、Fabric Loader ≥ 0.20.1、Fabric API 0.170.1+26.4.1、Java 25
- MaLiLib 0.31.2：客户端推荐，不是必需。装了才有 K 键配置面板和热键改键；不装就用默认配置，V / G 用默认键。服务端不用装 MaLiLib。
- Mod Menu 22.0.0-rc.3（可选）：在模组列表里多一个「配置」按钮，面板本身还是 MaLiLib 的。
- Litematica（可选，能接管它的拾取快捷键）、Axiom（可选，有共存模式）。

## 安装

服务端和客户端都放 `picktweak-1.0.9-mc26.4.jar`；客户端可以再装 MaLiLib 和 Mod Menu。

服务端管权威拾取：校验距离、算 NBT 和状态、发物品。客户端管输入和界面，也管不需要服务端的那部分，比如 ID / NBT / 状态复制、创造物品栏注入。

如果只装客户端、服务端没装这个模组，中键拾取就完全走原版。客户端不会自己造物品，不会出现假物品。Ctrl / Alt 还能往剪贴板复制 NBT 和状态，但不产生物品。太阳和月亮拾取、`/pbp give`、`/pbp reload` 都要服务端装了本模组才能用。

## 快捷键

装了 MaLiLib，可以在面板（K 键）的「热键」页改下面这些，表格里是默认值；不装 MaLiLib 时 V / G 用默认键，中键还是原版的「拾取」，改键在原版控制项里。

| 按键 | 作用 |
|---|---|
| 中键 | 远距离拾方块 / 实体。生物默认给头颅，其他给刷怪蛋或原版拾取物，展示框和画作给本体物品；框里有东西的展示框改成取框里那件物品（创造模式保留药水箭效果和玩家头颅资料） |
| Ctrl + 中键 | 把目标数据写进物品，带 NBT 的物品会在名字下面多一行紫色 `+NBT`。方块给方块实体 NBT；实体给刷怪蛋 / 盔甲架 / 展示框加 `entity_data`，画作加 `painting_variant`，放下能还原状态。要同时复制到剪贴板，得开 `blockPickerCopyNbt`（默认关） |
| Alt + 中键 | 把方块状态写进物品的 `block_state` 组件（放下能还原朝向、点亮状态），物品名下面显示紫色 `+State`。状态文本（比如 `facing=north,half=top`）会复制到剪贴板，开关是 `blockPickerCopyState`（默认开） |
| 展示框 + Ctrl / Alt | Ctrl 取展示框实体本身加 `entity_data`（框里的物品、旋转、隐形都在）；Alt 取框里的物品加完整 NBT；创造模式普通中键仅保留药水箭效果和玩家头颅资料，需允许 allowIncludeData |
| Ctrl + Alt + 中键 | 方块实体 NBT 和方块状态一起写 |
| V | 把目标 ID 复制到聊天栏和剪贴板；按住 Ctrl 改成 NBT |
| G | 拾取最合适的工具或武器 |
| K | 打开配置面板（要 MaLiLib） |
| Ctrl + 数字键（聊天框里） | 把对应快捷栏物品的 ID 写进输入框，1 到 0 每个槽都能单独改键 |

Ctrl / Alt 复制完的聊天提示默认关，想开就在面板「区块拾取」里打开 `blockPickerCopyNbtChatFeedback` / `blockPickerCopyStateChatFeedback`，`showCopiedNbt` 的美化 NBT 输出也归 Ctrl 那个提示开关管。

中键复制默认不写剪贴板：Ctrl 还是会往物品上写 NBT 并显示 `+NBT`，只是不复制，要复制得自己开 `blockPickerCopyNbt`。

另外，几种目标给的东西不太一样：

- 普通火和灵魂火给打火石；下落中的方块给落地后的方块物品，Ctrl 时带上方块状态。
- 刷怪笼（普通和试炼）给刷怪笼物品，并带上刷怪笼的方块实体 NBT（生物类型等，受服务端 `allowIncludeData` 约束）。
- 瞄太阳 / 月亮要服务端装了本模组。默认发光源方块（`sunItem` / `moonItem` 默认都是 `minecraft:light`）。如果主手或副手正拿着光源方块，每次拾取把光照等级往下调一格，0 到 15 循环（15 之后回到 0），聊天栏会报当前等级。
- 射线拾取会优先选择水中的可拾取生物；水面不再遮挡生物目标。流体拾取成桶默认关闭。客户端 `blockPickerPickFluids` 会随中键请求发送；服务端 `pickFluids` 是管理员侧许可。创造模式只需开启客户端选项即可把水 / 岩浆 / 粉雪拾取成对应桶；生存模式还需服务端 `pickFluids` 许可，并且背包已有对应桶，或服务端开启 `giveInSurvival` 才会凭空发放。
- 玩家给带皮肤数据的玩家头颅。`picktweak-overrides.json` 支持 ID、`ID[组件=JSON]` 和完整物品 JSON / SNBT，NBT 可以完全自己定，两端都生效。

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

两个命令都要服务端装了本模组。服务端没装时命令不可用，会静默返回，不写提示，也不在本地生成物品。服务端装了但请求被拒（`allowClientGive` 关着或者不是 OP），会有提示。

## 配置

| 文件 | 位置 | 内容 |
|---|---|---|
| `picktweak.json` | 客户端 | 全部客户端设置（含流体 / 光源开关），在 MaLiLib 面板（K 键）里编辑；没装 MaLiLib 时用默认值 |
| `picktweak-server.json` | 服务端 | 最大拾取距离、NBT / 状态开关、是否允许客户端发物品、生存模式是否发放、限流、附魔等级上限、流体拾取（默认关）、太阳 / 月亮物品（默认光源方块）、工具 / 武器物品表 |
| `picktweak-overrides.json` | 两端（各自读取） | 自定义映射：`方块 / 实体 -> 物品`；值支持 ID、`ID[组件=JSON]`、完整物品 JSON / SNBT（含 NBT），缺失时自动写入模板 |

旧版本的 `pickblockpro-server.json` / `pickblockpro-overrides.json` 会在首次启动时自动迁移读取，并写出新的文件名。

## 服务端安全默认值

服务端默认按防刷物品来配，专用服务器要放开就自己调：

- `allowClientGive = false`：默认拒绝客户端发来的工具 / 武器发放请求
- `giveInSurvival = false`：生存模式不凭空发新物品，只切到背包里已有的同类物品
- GiveTool 和 reload 默认要 OP：`requireOpForGive` / `requireOpForReload` 默认 `true`，非 OP 的请求会被拒绝
- 每玩家限流 `rateLimitPerSecond` 默认 `20`，可配 1~200；超过速率的请求直接丢掉
- 最大拾取距离 `maxPickDistance` / `maxEntityPickDistance` 默认 100，可配 1~512；附魔等级上限 `maxEnchantLevel` 默认 255，这些都能改

单人游戏或者自己信得过的服务器，确认后再打开 `allowClientGive` / `giveInSurvival`。

## 构建

```bash
./gradlew build     # 产物：build/libs/picktweak-1.0.9.jar
./gradlew smoke     # 冒烟测试，不启动游戏
```

## 许可

MIT
