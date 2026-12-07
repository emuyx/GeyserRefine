# GeyserRefine Extension API

[简体中文](API.md) | [English](API.en.md)

GeyserRefine exposes a read-only API that other Geyser extensions can use to check whether a player
is a NetEase client and to read NetEase account information.

API entry points:

```java
com.emuyx.geyserrefine.api.GeyserRefineApi
com.emuyx.geyserrefine.api.NeteasePlayerInfo
```

## 1. Declare the dependency in extension.yml

A consumer extension must depend on `geyserrefine`, so Geyser loads GeyserRefine first and both
extensions share the same API classes:

```yaml
id: myextension
name: MyExtension
main: com.example.MyExtension
api: 2.12.1
version: 1.0.0

dependencies:
  geyserrefine:
    required: true
```

`api` must be at least `2.9.0` (required by Geyser's extension dependency mechanism).

## 2. Compile-time dependency

Use `GeyserRefine.jar` as a `compileOnly` dependency. Do not shade or bundle the API package:

```kotlin
dependencies {
    compileOnly(files("libs/GeyserRefine.jar"))
}
```

> The API instance is a static singleton and must be loaded by GeyserRefine's extension classloader.
> If a consumer bundles its own copy, it gets a different static instance and `isAvailable()` will
> always return `false`.

## 3. Example

```java
import com.emuyx.geyserrefine.api.GeyserRefineApi;
import com.emuyx.geyserrefine.api.NeteasePlayerInfo;
import org.geysermc.event.subscribe.Subscribe;
import org.geysermc.geyser.api.event.bedrock.SessionJoinEvent;

public final class MyExtension implements Extension {

    @Subscribe
    public void onSessionJoin(SessionJoinEvent event) {
        if (!GeyserRefineApi.isAvailable()) {
            return;
        }

        NeteasePlayerInfo info = GeyserRefineApi.get().getPlayerInfo(event.connection());
        if (info == null) {
            return; // regular Bedrock player, or NetEase auth is not complete yet
        }

        System.out.println("NetEase player: " + info.neteaseName()
            + " uid=" + info.neteaseUid()
            + " protocol=" + info.protocolVersion()
            + " singleChain=" + info.singleChain());
    }
}
```

`SessionJoinEvent` fires after NetEase authentication completes, so `getPlayerInfo` is available by then.

## 4. API methods

```java
boolean available = GeyserRefineApi.isAvailable();
GeyserRefineApi api = GeyserRefineApi.get(); // throws IllegalStateException if not installed

boolean netease = api.isNetease(geyserSession);
boolean netease2 = api.isNetease(geyserConnection);

NeteasePlayerInfo info = api.getPlayerInfo(geyserSession);
NeteasePlayerInfo info2 = api.getPlayerInfo(geyserConnection);
NeteasePlayerInfo info3 = api.getPlayerInfo(uuid); // Java/Geyser UUID or NetEase identity UUID

Collection<NeteasePlayerInfo> online = api.getOnlinePlayers();
```

Returns `null` for non-NetEase players, before authentication completes, or when the UUID is unknown.
`getOnlinePlayers()` returns an immutable snapshot.

## 5. `NeteasePlayerInfo` fields

| Method | Description |
|---|---|
| `uuid()` | Player UUID used by Geyser/Java; may be `null` very early |
| `neteaseIdentity()` | Identity UUID from the NetEase certificate chain |
| `name()` | Name seen by Geyser/Java; pinyin when `translate-netease-names` is enabled |
| `neteaseName()` | Original NetEase display name |
| `neteaseUid()` | Numeric NetEase account UID |
| `xuid()` | XUID from the NetEase login chain; may be an empty string |
| `environment()` | `environment` field from the NetEase login chain |
| `protocolVersion()` | NetEase client protocol number (819 / 860 / 898) |
| `singleChain()` | Whether the player logged in with a single-entry (relay) chain |
| `issuedAt()` | Issue time from the NetEase login chain |

## 6. Lifecycle

- The API is installed when GeyserRefine starts or reloads. If it is not installed, `isAvailable()` returns `false`.
- Players are registered only after successful authentication and removed on disconnect.
- `NeteasePlayerInfo` is immutable and safe to read across threads.

## 7. Version compatibility

- `GeyserRefineApi.API_VERSION` is the binary API version, currently `1`.
- GeyserRefine requires **Geyser 2.12.1+**.
