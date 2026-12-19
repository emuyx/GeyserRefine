# GeyserRefine

[简体中文](README.md) | [English](README.en.md)

一个给 Geyser 用的小扩展，让基岩版玩家——包括网易版我的世界——在 Java 服务器里玩得更顺手一点 (￣▽￣)ノ

它主要做两件事：

- 给基岩版客户端补一些界面和辅助功能，比如服务器设置菜单、夜视、坐标、游玩天数、Toast、可选材质等；
- 让网易版客户端也能连接使用上游 Geyser 的 Java 服务器，同时不影响国际版基岩玩家。

不需要改动 Geyser 本体，把 jar 放进 `extensions/` 就能用。网易功能也全部集中在这个扩展里，不需要额外的服务端插件配合。

## 环境要求

- Geyser **2.12.2 或更高版本**（扩展 API `2.12.2`）
- JDK 21
- 网易客户端协议：**819 / 860 / 898**（对应网易 1.21.93 / 1.21.124 / 1.21.130）
- 国际版客户端版本跟随 Geyser 支持的 Bedrock 协议

> 网易客户端只支持 RakNet。最新 Geyser 已经移除 RakNet-only 传输，所以请使用
> `transport: both`，并给 WebRTC 分配一个和 RakNet 不同的端口（例如在 `bedrock` 段设置
> `webrtc-port: 19133`）。如果只用 `nethernet`，网易客户端会连不上，但国际版不受影响。

## 功能

### 客户端体验

- 暂停菜单的“服务器设置”会打开综合设置，主菜单里也能快速重连、看进度和统计、调整界面元素。
- 夜视、屏幕坐标、游玩天数、减少挖掘粒子、高级提示框、自定义头颅、链接前提示、强制疾跑。
- 加入服务器时显示一条可自定义的 Toast。
- 可选材质按客户端类型分流：`both`、`international`、`netease` 三个目录。
- 玩家个人设置里有“击中实体音效”，可以单独关闭扩展补充的命中音。
- 矛的戳刺冷却、命中/未命中音效；关闭“矛音效与攻速修复”后会恢复 Geyser 原版行为。
- 触屏击空挥手：默认关闭。关闭时不播放 Geyser 为触屏玩家补发的挥手动画；需要时可在个人设置中打开。
- 强制疾跑/疾跑攻击不再因受伤或攻击被取消。
- 可选 PvP 延迟补偿：服务器在 `config.yml` 中允许（默认允许），玩家再在个人设置里开启
  （默认关闭）。开启后对略超原版距离的攻击临时调整 serverbound 位置，减少延迟造成的空刀。
  该功能类似 reach 补偿，可能被反作弊判定为异常移动；实际伤害、目标位置和击退仍由服务器判定。

### 网易版

- RakNet v8 接入、网易登录链校验、网易 819/860/898 编解码。
- 国际版和网易版共用同一个 RakNet 端口，国际版继续走 Geyser 原版登录和编解码。
- 方块哈希、物品注册表、容器槽位、粒子、配方/创造栏、生物群系和实体回退等内容投影。
- 兼容原版 Floodgate，不用替换或修改 Floodgate。
- 网易资源包分流（`packs/netease`、`packs/international`）。
- 可选中文玩家名转拼音。
- 单段证书链（网易房间/跨服中转）默认关闭，需要显式开启并配置受信任的中转地址。
- `netease.yml` 顶部有网易功能总开关，一键关闭全部网易支持。

## 安装

1. 把 `GeyserRefine.jar` 放进 Geyser 的 `extensions/` 目录。
2. 启动一次服务器，扩展会创建 `extensions/geyserrefine/` 数据目录。
3. 按需修改配置，重启或者执行 `/geyser reload`。
4. 如果要用网易版，确认 Geyser 使用 `transport: both`，并给 `webrtc-port` 分配独立端口。

目录大概长这样：

```text
extensions/
├─ GeyserRefine.jar
└─ geyserrefine/
   ├─ config.yml          # 通用开关
   ├─ toast.yml           # 加入提示
   ├─ netease.yml         # 网易相关配置
   ├─ player_settings.json
   ├─ packs/              # 网易侧强制分流资源包
   │  ├─ netease/
   │  └─ international/
   └─ opt_packs/          # 可选材质
      ├─ both/
      ├─ international/
      └─ netease/
```

## 配置

### config.yml

| 选项 | 默认 | 说明 |
|---|---|---|
| `debug` | `false` | 总调试开关，开启后会输出扩展和网易侧的详细诊断日志 |
| `night-vision-enabled` | `true` | 关闭后隐藏夜视设置项，并停止伪造夜视 |
| `spear-fix-enabled` | `true` | 关闭后同时禁用矛音效和矛戳刺攻速修复 |
| `toast-enabled` | `true` | 关闭后完全禁用加入 Toast（还要配合 `toast.yml` 的 `enabled`） |
| `pvp-compensation` | `true` | PvP 补偿总开关；默认允许，玩家需在个人设置中自行开启（个人默认关） |
| `pvp-reach-extra` | `0.5` | PvP 补偿允许的最大额外距离（方块），建议 0.3–0.8 |

### netease.yml

常用项：

| 选项 | 默认 | 说明 |
|---|---|---|
| `netease-enabled` | `true` | 网易功能总开关 |
| `floodgate-client-version` | `"3.10"` | 向 Floodgate 报告的网易客户端版本；填 `auto` 时按协议自动选择 |
| `text-display-name-height` | `1.4` | 无法确定目标实体高度时的回退值；正常会按所附着/附近 NPC 实体的碰撞箱高度自动定位 |
| `only-netease-clients` | `false` | 只允许网易客户端进入 |
| `allow-single-chain` | `false` | 接受单段网易证书链（房间/跨服中转时使用） |
| `trusted-relay-addresses` | `""` | 允许发送单段链的中转 IP，逗号分隔 |
| `debug-mode` | `false` | 只打开网易侧的详细日志 |

其余选项在 `netease.yml` 里都有中英双语注释，按需改就好。

## 命令

```text
/geyserrefine reload
```

热重载 `config.yml`、`toast.yml`、`netease.yml` 和 `opt_packs`，并刷新在线玩家的夜视状态。
网易监听器/注册表不会重建，在线网易玩家不会被踢；只有关闭 `netease-enabled` 时才会断开现有
网易会话。控制台直接输入 `geyserrefine reload`；游戏内需要 `geyserrefine.command.reload` 权限。

## 资源包

- `packs/netease`：只发给网易客户端。
- `packs/international`：只发给国际版基岩客户端。
- `opt_packs/both`：所有人都会收到。
- `opt_packs/netease` / `opt_packs/international`：只发给对应客户端类型。

`packs` 和 `opt_packs` 都支持 `.zip` 与 `.mcpack`。可选材质还需要玩家在设置里打开
“可选资源包”开关。

### 独立战斗资源包

`resourcepack/` 是国际版独立的 Bedrock 资源包源码（仿 Java 第一人称挥砍/抬手动画、矛抬起
动画、满冷却准星指示与高版本战斗音效），**不会打包进 `GeyserRefine.jar`**；`resourcepack-netease/`
是适配网易 1.21.x 的分支（移除 26.70+ 实体格式、矛与 kinetic 查询等网易不支持内容）。构建时
分别产出：

- `build/resourcepacks/GeyserRefineCombatPack.mcpack`（国际版）
- `build/resourcepacks/GeyserRefineCombatPack-Netease.mcpack`（网易版）

部署建议：国际版放进 `extensions/geyserrefine/packs/international/`，网易版放进
`extensions/geyserrefine/packs/netease/`（`.mcpack`/`.zip`，自动分流且 HIGH 优先级高于
Geyser 集成包）。

- 满冷却准星指示需要 Geyser 集成资源包保持启用（`enable-integrated-pack: true`），且本包
  优先级高于 Geyser 集成包（放在 Geyser `packs/`、`geyserrefine/packs/*` 或 `opt_packs/` 均可）。
- 插件通过资源包 UUID 判断该会话是否加载了战斗包；只有加载后才会发送准星指示状态并启用
  按攻击强度门控的补充强击音。纯客户端本地安装无法被插件感知。

## 给其他扩展的 API

见 [API.md](API.md)。扩展 id 是 `geyserrefine`，API 包是
`com.emuyx.geyserrefine.api`。

## 构建

需要 JDK 21：

```bash
./gradlew clean build
```

产物在 `build/libs/GeyserRefine.jar`，同时单独产出独立战斗资源包
`build/resourcepacks/GeyserRefineCombatPack.mcpack`（国际版）与
`build/resourcepacks/GeyserRefineCombatPack-Netease.mcpack`（网易版），都不包含在 jar 内。

Geyser、Cloudburst Protocol、Netty、fastutil、Gson 等运行时依赖都由 Geyser 提供，不会打包进
jar；唯一打包的第三方库是用于中文名转拼音的 `pinyin4j`。

## 已知限制

- 网易客户端只支持 RakNet，仅 NetherNet 的传输无法接入网易客户端。
- 网易 PC 客户端使用另一套协议，不在支持范围内。
- 网易客户端版本支持 1.21.93 / 1.21.124 / 1.21.130。
- 新版 Java 内容会被降级：未知方块显示为近似方块，未知物品会替换成带原标识符的替代品。
- 扩展通过 `sun.misc.Unsafe` 和反射接入 Geyser 内部网络与注册表，Geyser 大版本升级后需要重新验证。
- 单段证书链只应在受信任的网易房间/跨服中转后开启，并配置好 `trusted-relay-addresses`。

## 许可与致谢

项目使用 MIT License。`src/main/resources/netease/` 下的网易/第三方协议数据来自 Nukkit-MOT、
[布吉岛Geyser](https://github.com/mc-dreamland/Geyser)、
[网易基岩版协议](https://github.com/mc-dreamland/Protocol) 和网易客户端注册表，受各自条款约束，
不包含在本项目的 MIT 授权中。详见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

本项目不是 GeyserMC、Mojang、微软或网易官方项目。Minecraft 是 Mojang Synergies AB 的商标，
网易版我的世界是网易公司的商标。

有问题欢迎提 Issue，看到会尽量回～ (｡･ω･｡)
