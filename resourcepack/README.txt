GeyserRefine Combat Pack
========================

来源与修改说明

基座原包：Blurry's Crossplay Animations 2.0，作者 Blurry FACE。
本包完整保留其内容，并在其之上做了修改。

手臂姿势参考：Java HVB v1.4.0（Java hands and view bobbing），作者 ElFlxen。
数值来源：Minecraft Java 版 1.21.6 客户端，由反汇编得出，非估算。

本仓库（GeyserRefine）在魔改版基础上新增 / 适配：
1. 矛的第一人称抬手 / 冷却回位动画（木/石/铜/铁金/钻/下界合金 分档）。
2. Java 风格满冷却准星指示（由 GeyserRefine 插件在准星模式 + 冷却已满 +
   指向攻击距离内的存活生物时驱动；覆盖 Geyser 集成资源包的
   attack_indicator 冷却条定义，不修改 Geyser 自带包）。
   满指示贴图 textures/geyserrefine/ui/crosshair_attack_indicator_full.png
   从 Java 原版客户端 assets/minecraft/textures/gui/sprites/hud/ 提取。
3. 高版本 Java 战斗音效：game.player.attack.strong / .weak(nodamage) / .critical
   与 geyseropt:entity.player.attack.sweep / .knockback 的 OGG 音源与音量均直接提取自
   Java 原版客户端资源（entity/player/attack/strong1-6、weak1-4、crit1-3、
   sweep1-7、knockback1-4，音量按原版 sounds.json）。
4. 适配最新基岩版（26.70+）：
   - player.entity.json 同步最新原版：补齐 first_person_attack_rotation_item /
     first_person_breathing_bob / first_person_crossbow_hold 动画别名，
     移除已不存在的 spectator 渲染控制器引用与旧版 min_engine_version 兼容键；
   - 手持物品模型保持原版式自动骨骼挂载（不使用显式 binding，避免与
     原版几何坐标框架叠加造成错位）。

注意：
- 本资源包需要以高于 GeyserIntegratedPack（PriorityOption.LOW）的优先级加载，
  并需要 Geyser 的集成资源包启用（enable-integrated-pack: true，默认开启）才能
  显示满冷却准星指示。
- 准星指示需要 GeyserRefine 插件识别本资源包 UUID 并发送状态；纯客户端本地
  加载无法被插件检测，请通过 Geyser packs/ 或 GeyserRefine packs/ 下发。

仅供学习使用。
