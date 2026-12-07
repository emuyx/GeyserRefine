# 第三方声明

[简体中文](THIRD_PARTY_NOTICES.md) | [English](THIRD_PARTY_NOTICES.en.md)

GeyserRefine 以 MIT License 发布（见 `LICENSE`）。项目基于并重新分发以下项目的部分代码和数据。
本仓库的 MIT 授权不覆盖这些第三方条款。

## Geyser / GeyserMC

- 来源：<https://github.com/GeyserMC/Geyser>
- 许可：MIT
- 用途：`handler/LoggingPacketHandler.java` 和 `handler/UpstreamHandlerBase.java` 的部分实现改编自
  Geyser；扩展 API、协议结构和数据包语义也基于 Geyser。
- 版权归 GeyserMC 贡献者所有。

## pinyin4j

- 坐标：`com.belerweb:pinyin4j:2.5.1`
- 来源：<https://github.com/belerweb/pinyin4j>
- 许可：BSD
- 用途：为可选的 `translate-netease-names` 功能提供中文转拼音能力。库类已打包进发布版扩展 jar。

## Nukkit-MOT

- 来源：<https://github.com/MemoriesOfTime/Nukkit-MOT>
- 许可：GNU Lesser General Public License v3.0（LGPL-3.0）
- 用途：`src/main/resources/netease/` 下的网易客户端方块与物品注册表数据
  （`block_states_netease_819.dat`、`block_states_netease_860.dat`、
  `runtime_item_states_netease_860.json`、`item_components_netease_860.nbt`）来自 Nukkit-MOT。

## 布吉岛Geyser 与网易基岩版协议

- 布吉岛Geyser（网易 Geyser 分支）：<https://github.com/mc-dreamland/Geyser>
- 网易基岩版协议：<https://github.com/mc-dreamland/Protocol>
- 用途：项目在开发与测试过程中参考了该网易 Geyser 分支及其协议知识/资源数据；网易版
  Cloudburst Protocol 库（`Protocol-3.0-netease`）也来源于该项目。

## 网易客户端数据

`src/main/resources/netease/` 下的其余文件（旧版方块调色板、创造栏物品列表、物品组件/状态表、
生物群系定义和实体标识符）来自或生成自布吉岛Geyser 与网易客户端注册表。

Minecraft 是 Mojang Synergies AB 的商标，网易版我的世界是网易公司的商标。本项目与
Mojang、Microsoft 或网易没有官方关联。上述第三方客户端资源并非由本项目创作，也不在本仓库
MIT 授权范围内；它们仅用于协议兼容。如果你重新分发本项目或其 jar，请自行遵守适用的第三方条款。

## 仅作参考的源码

以下内容仅用于开发参考，**不**随本仓库或发布版分发：

- Geyser 源码与 standalone 构建（`Geyser-master.zip`、`Geyser-Standalone.jar`）
- Cloudburst Protocol 源码（`Protocol-3.0*.zip`）
- Nukkit-MOT 源码树
- 布吉岛Geyser 源码树：<https://github.com/mc-dreamland/Geyser>
- 网易基岩版协议源码树：<https://github.com/mc-dreamland/Protocol>
