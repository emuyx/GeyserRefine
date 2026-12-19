# GeyserRefine

[简体中文](README.md) | [English](README.en.md)

A small Geyser extension that makes life a little nicer for Bedrock players — including NetEase Minecraft — on Java servers (￣▽￣)ノ

It mainly does two things:

- adds some client-side UI and quality-of-life features for Bedrock clients, such as a server settings menu, night vision, coordinates, days played, toasts, and optional packs;
- lets NetEase clients connect to a Java server that uses upstream Geyser, without affecting international Bedrock players.

You do not need to modify Geyser itself. Drop the jar into `extensions/` and you are good to go. NetEase support is bundled into the same extension, so no extra server plugin is required.

## Requirements

- Geyser **2.12.2 or newer** (extension API `2.12.2`)
- JDK 21
- NetEase client protocols: **819 / 860 / 898** (NetEase 1.21.93 / 1.21.124 / 1.21.130)
- International Bedrock clients follow the protocols supported by Geyser

> NetEase clients only support RakNet. Recent Geyser versions removed RakNet-only transport, so use
> `transport: both` and give WebRTC a different port from RakNet (for example, set
> `webrtc-port: 19133` under the `bedrock` section). With `nethernet` only, NetEase clients cannot
> connect, but international clients are unaffected.

## Features

### Client experience

- The pause menu's "Server Settings" opens the full settings form; the main menu also offers quick reconnect, advancements, statistics, and interface element controls.
- Night vision, on-screen coordinates, days played, reduced mining particles, advanced tooltips, custom skulls, link warnings, and force sprint.
- A customizable toast when joining the server.
- Optional packs routed per client type: `both`, `international`, and `netease` directories.
- A per-player "hit entity sound" toggle for the hit sounds added by the extension.
- Spear thrust cooldown and hit/miss sounds; turning off "spear sounds and attack-speed fix" restores vanilla Geyser behaviour.
- Touch miss swing: off by default. When off, the extra swing animation Geyser sends to touch players is suppressed; it can be enabled per player in the settings.
- Force sprint / sprint attacks are no longer cancelled by damage or attacks.
- Optional PvP latency compensation: allowed by the server in `config.yml` (allowed by default) and
  enabled per player in their own settings (off by default). It temporarily adjusts the serverbound
  position for slightly out-of-range attacks to reduce latency-induced misses. This is reach-like
  compensation and may trigger anti-cheat movement checks; damage, target position and knockback
  remain server-authoritative.

### NetEase Edition

- RakNet v8 support, NetEase login chain validation, and NetEase 819/860/898 codecs.
- International and NetEase clients share the same RakNet port; international clients keep using Geyser's original login and codecs.
- Content projection for block hashes, item registries, container slots, particles, recipes/creative menu, biomes, and entity fallbacks.
- Compatible with vanilla Floodgate; no replacement or modification needed.
- Routed NetEase resource packs (`packs/netease`, `packs/international`).
- Optional Chinese-to-pinyin player names.
- Single-entry certificate chains (NetEase rooms/cross-server relays) are disabled by default and must be enabled explicitly with trusted relay addresses.
- A master switch at the top of `netease.yml` disables all NetEase support in one go.

## Installation

1. Put `GeyserRefine.jar` into Geyser's `extensions/` directory.
2. Start the server once; the extension creates `extensions/geyserrefine/`.
3. Adjust the config as needed, then restart or run `/geyser reload`.
4. For NetEase clients, make sure Geyser uses `transport: both` and give `webrtc-port` its own port.

The data directory looks roughly like this:

```text
extensions/
├─ GeyserRefine.jar
└─ geyserrefine/
   ├─ config.yml          # general switches
   ├─ toast.yml           # join toast
   ├─ netease.yml         # NetEase options
   ├─ player_settings.json
   ├─ packs/              # routed NetEase resource packs
   │  ├─ netease/
   │  └─ international/
   └─ opt_packs/          # optional packs
      ├─ both/
      ├─ international/
      └─ netease/
```

## Configuration

### config.yml

| Option | Default | Description |
|---|---|---|
| `debug` | `false` | Global debug switch; enables verbose extension and NetEase diagnostics |
| `night-vision-enabled` | `true` | Hides the night vision option and stops fake night vision when disabled |
| `spear-fix-enabled` | `true` | Disables both spear sounds and the spear thrust attack-speed fix when off |
| `toast-enabled` | `true` | Disables the join toast entirely (also requires `enabled` in `toast.yml`) |
| `pvp-compensation` | `true` | PvP compensation master switch; players must also enable it in their own settings (off by default) |
| `pvp-reach-extra` | `0.5` | Maximum extra distance used by PvP compensation (blocks); 0.3–0.8 recommended |

### netease.yml

Common options:

| Option | Default | Description |
|---|---|---|
| `netease-enabled` | `true` | Master switch for NetEase support |
| `floodgate-client-version` | `"3.10"` | NetEase client version reported to Floodgate; `auto` selects per protocol |
| `text-display-name-height` | `1.4` | Fallback when the target entity height is unknown; normally uses the attached/nearby NPC entity height |
| `only-netease-clients` | `false` | Only allow NetEase clients |
| `allow-single-chain` | `false` | Accept single-entry NetEase certificate chains (for rooms/relays) |
| `trusted-relay-addresses` | `""` | Comma-separated relay IPs allowed to send single-chain logins |
| `debug-mode` | `false` | NetEase-only verbose logging |

The rest of the options have bilingual comments in `netease.yml`.

## Commands

```text
/geyserrefine reload
```

Hot-reloads `config.yml`, `toast.yml`, `netease.yml`, and `opt_packs`, and refreshes night vision for online players.
The NetEase listener/registries are not rebuilt, so online NetEase players are not kicked; only disabling
`netease-enabled` disconnects existing NetEase sessions. Run `geyserrefine reload` from the console; in-game
it requires the `geyserrefine.command.reload` permission.

## Resource packs

- `packs/netease`: sent only to NetEase clients.
- `packs/international`: sent only to international Bedrock clients.
- `opt_packs/both`: sent to everyone.
- `opt_packs/netease` / `opt_packs/international`: sent only to the matching client type.

`packs` and `opt_packs` both support `.zip` and `.mcpack`. Optional packs also require the player to enable
"optional resource packs" in their settings.

### Standalone combat resource pack

`resourcepack/` contains the source of the standalone international Bedrock resource pack (Java-like
first-person swing/cooldown-raise animations, spear raise animations, the full-cooldown crosshair
indicator and high-version combat sounds). It is **not bundled into `GeyserRefine.jar`**;
`resourcepack-netease/` is the NetEase 1.21.x branch (no 26.70+ entity format, spear or kinetic
queries). The build separately produces:

- `build/resourcepacks/GeyserRefineCombatPack.mcpack` (international)
- `build/resourcepacks/GeyserRefineCombatPack-Netease.mcpack` (NetEase)

Recommended layout: put the international pack in `extensions/geyserrefine/packs/international/` and
the NetEase pack in `extensions/geyserrefine/packs/netease/` (routed per client type, HIGH priority
above Geyser's integrated pack).

- The full-cooldown crosshair indicator requires Geyser's integrated pack to stay enabled
  (`enable-integrated-pack: true`) and this pack to load with higher priority than it (Geyser
  `packs/`, `geyserrefine/packs/*`, or `opt_packs/` all work).
- The extension detects the combat pack by UUID per session; only then does it send crosshair
  indicator state and gate its supplementary strong-hit sound by attack strength. A client-local-only
  installation cannot be detected by the extension.

## API for other extensions

See [API.en.md](API.en.md). The extension id is `geyserrefine`, and the API package is
`com.emuyx.geyserrefine.api`.

## Building

JDK 21 is required:

```bash
./gradlew clean build
```

The output is `build/libs/GeyserRefine.jar`, plus separate standalone combat resource packs at
`build/resourcepacks/GeyserRefineCombatPack.mcpack` (international) and
`build/resourcepacks/GeyserRefineCombatPack-Netease.mcpack` (NetEase), neither included in the jar.

Geyser, Cloudburst Protocol, Netty, fastutil, Gson, and other runtime dependencies are provided by Geyser
and are not bundled. The only bundled third-party library is `pinyin4j`, used for optional Chinese-to-pinyin
name conversion.

## Known limitations

- NetEase clients only support RakNet; a NetherNet-only transport cannot accept NetEase clients.
- NetEase PC clients use a different protocol and are not supported.
- Supported NetEase client versions are 1.21.93 / 1.21.124 / 1.21.130.
- Newer Java content is downgraded: unknown blocks appear as approximate blocks, and unknown items are replaced with a substitute carrying the original identifier.
- The extension uses `sun.misc.Unsafe` and reflection to hook into Geyser's internal networking and registries. Re-test after major Geyser updates.
- Only enable single-entry certificate chains behind a trusted NetEase room/cross-server relay, and configure `trusted-relay-addresses`.

## License and credits

This project is licensed under the MIT License. The NetEase/third-party protocol data under
`src/main/resources/netease/` comes from Nukkit-MOT,
[布吉岛Geyser](https://github.com/mc-dreamland/Geyser),
[NetEase Bedrock protocol](https://github.com/mc-dreamland/Protocol), and NetEase client registries.
It is subject to the respective third-party terms and is not covered by this project's MIT grant.
See [THIRD_PARTY_NOTICES.en.md](THIRD_PARTY_NOTICES.en.md) for details.

This project is not an official GeyserMC, Mojang, Microsoft, or NetEase project. Minecraft is a trademark
of Mojang Synergies AB. NetEase Minecraft is a trademark of NetEase, Inc.

Issues are welcome — I will try to reply when I can (｡･ω･｡)
