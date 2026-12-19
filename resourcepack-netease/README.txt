GeyserRefine Combat Pack (NetEase / 网易版)
==========================================

来源与修改说明

基座原包：Blurry's Crossplay Animations 2.0，作者 Blurry FACE。
本包完整保留其内容，并在其之上做了修改。

手臂姿势参考：Java HVB v1.4.0（Java hands and view bobbing），作者 ElFlxen。
数值来源：Minecraft Java 版 1.21.6 客户端，由反汇编得出，非估算。

本包是 GeyserRefine 战斗资源包的网易版分支，面向网易基岩版
1.21.93 / 1.21.124 / 1.21.130：
1. 动画、模型、控制器与 player.entity.json 直接沿用原网易版魔改包
   （已确认在网易客户端表现正常，不使用 26.70+ 的 1.26.0 实体格式）；
2. 保留仿 Java 第一人称挥砍/抬手/冷却动画（剑/斧/锤/工具/三叉戟/空手）；
3. Java 风格满冷却准星指示（需 GeyserRefine 插件识别本包 UUID 并在
   准星模式 + 冷却已满 + 指向攻击距离内的存活生物时驱动；覆盖 Geyser
   集成资源包的 attack_indicator 冷却条定义，不修改 Geyser 自带包）。
   满指示贴图 textures/geyserrefine/ui/crosshair_attack_indicator_full.png
   从 Java 原版客户端 assets/minecraft/textures/gui/sprites/hud/ 提取。
4. 高版本 Java 战斗音效：game.player.attack.strong / .weak(nodamage) /
   .critical 与 geyseropt:entity.player.attack.sweep / .knockback 的 OGG
   音源与音量直接提取自 Java 原版客户端资源
   （entity/player/attack/strong1-6、weak1-4、crit1-3、sweep1-7、knockback1-4）。

部署建议：
- 通过 GeyserRefine 分流目录 extensions/geyserrefine/packs/netease/ 下发
  本包；国际版使用 packs/international/ 下的 GeyserRefineCombatPack.mcpack；
- 本资源包需要 Geyser 集成资源包启用（enable-integrated-pack: true）才能
  显示满冷却准星指示；分流目录以 PriorityOption.HIGH 注册，高于集成包 LOW。

仅供学习使用。
