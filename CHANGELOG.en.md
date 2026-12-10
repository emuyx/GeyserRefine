# Changelog

[简体中文](CHANGELOG.md) | [English](CHANGELOG.en.md)

## 0.1.0

First public release.

### Client experience

- Main menu and server settings menu: quick reconnect, advancements, statistics, auxiliary settings, and interface elements.
- Night vision, on-screen coordinates, days played, reduced mining particles, advanced tooltips, custom skulls, link warnings, and force sprint.
- Join toast, optional packs, hit entity sound, and miss-sound toggle.
- Restored the per-player "touch miss swing" setting, off by default; when off, the extra swing animation Geyser sends to touch players is suppressed.
- Spear thrust cooldown and hit/miss sounds.
- `config.yml` controls global debug logging, night vision, spear sounds and attack-speed fix, and toast.
- `/geyserrefine reload` hot-reloads configuration and optional packs.

### NetEase Edition

- RakNet v8 support and NetEase 819/860/898 codecs.
- NetEase login chain validation, optional single-entry chains, and Floodgate compatibility.
- Content projection for blocks, items, containers, particles, recipes, biomes, and entities.
- Routed NetEase and international resource packs.
- `netease.yml` provides a NetEase master switch, debug logging, client version, and other options.
- Synced the latest Nukkit-MOT NetEase 819/860 block registries; 819 now uses its NetEase-native item/component tables.
- Added a NetEase `ClientCacheBlobStatus` serializer for large blob acknowledgements during lobby loads.
- Fixed text-display entities (multi-line NPC names) not rendering on NetEase clients: Geyser 2.12.2
  `DebugDrawer` text is bridged to the text-display armor stand's nametag, and newer debug shapes
  unsupported by NetEase v898 are dropped.
- Fixed a null-UUID NPE in `SessionDisconnectEvent` when a NetEase session disconnects early.
- Force sprint now re-asserts sprint after damage or a sprint attack instead of being cancelled.
- Added PvP latency compensation: `pvp-compensation` is the server master switch (allowed by
  default) and each player can enable it in their own settings (off by default); `pvp-reach-extra`
  controls the maximum extra distance. Slightly out-of-range attacks temporarily adjust the
  serverbound position to reduce latency-induced misses. Reach-like; may trigger anti-cheat.
- Added `text-display-name-height` (default `1.4`) as a fallback when the target entity height is
  unknown; NetEase nametags normally use the attached/nearby NPC entity's bounding-box height and
  adapt to standing/sitting/vehicle heights.
- `/geyserrefine reload` is now a lightweight reload: it no longer rebuilds the NetEase listener or
  registries, so online NetEase players are not kicked; only disabling `netease-enabled` disconnects them.

### Compatibility

- Targets Geyser 2.12.2+ and extension API `2.12.2`; adapted to Bedrock 26.70.
- `PlayerAuthInput` wraps the latest vanilla translator and follows Geyser's vehicle and input fixes.
- Updated for Geyser's server-settings rate limit, resource pack registration API, and login flow.
- Handles NetEase resource pack response status 5 (`DOWNLOAD_FAILED`).
