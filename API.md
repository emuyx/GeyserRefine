# GeyserRefine 扩展 API

[简体中文](API.md) | [English](API.en.md)

GeyserRefine 暴露一个只读 API，其他 Geyser 扩展可以用它判断玩家是否来自网易客户端，并读取
网易账号信息。

API 入口：

```java
com.emuyx.geyserrefine.api.GeyserRefineApi
com.emuyx.geyserrefine.api.NeteasePlayerInfo
```

## 1. 在 extension.yml 中声明依赖

消费者扩展必须依赖 `geyserrefine`，这样 Geyser 会先加载 GeyserRefine，并让两个扩展共享同一份
API 类：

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

`api` 至少为 `2.9.0`（Geyser 扩展依赖机制的要求）。

## 2. 编译依赖

把 `GeyserRefine.jar` 作为 `compileOnly` 依赖，不要 shade 或打包 API 包：

```kotlin
dependencies {
    compileOnly(files("libs/GeyserRefine.jar"))
}
```

> API 实例是静态单例，必须由 GeyserRefine 的扩展 classloader 加载。消费者自己打包副本会得到
> 另一个静态实例，`isAvailable()` 永远为 `false`。

## 3. 代码示例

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
            return; // 普通基岩版玩家，或网易认证尚未完成
        }

        System.out.println("NetEase player: " + info.neteaseName()
            + " uid=" + info.neteaseUid()
            + " protocol=" + info.protocolVersion()
            + " singleChain=" + info.singleChain());
    }
}
```

`SessionJoinEvent` 发生在网易认证完成之后，此时 `getPlayerInfo` 已经可用。

## 4. API 方法

```java
boolean available = GeyserRefineApi.isAvailable();
GeyserRefineApi api = GeyserRefineApi.get(); // 未安装时抛 IllegalStateException

boolean netease = api.isNetease(geyserSession);
boolean netease2 = api.isNetease(geyserConnection);

NeteasePlayerInfo info = api.getPlayerInfo(geyserSession);
NeteasePlayerInfo info2 = api.getPlayerInfo(geyserConnection);
NeteasePlayerInfo info3 = api.getPlayerInfo(uuid); // Java/Geyser UUID 或网易 identity UUID

Collection<NeteasePlayerInfo> online = api.getOnlinePlayers();
```

非网易玩家、认证尚未完成、或 UUID 不存在时返回 `null`。`getOnlinePlayers()` 返回不可变快照。

## 5. `NeteasePlayerInfo` 字段

| 方法 | 说明 |
|---|---|
| `uuid()` | Geyser/Java 使用的玩家 UUID；可能为 `null`（极早期） |
| `neteaseIdentity()` | 网易证书链中的 identity UUID |
| `name()` | Geyser/Java 看到的玩家名；开启 `translate-netease-names` 时为拼音名 |
| `neteaseName()` | 网易原始显示名 |
| `neteaseUid()` | 网易账号数字 UID |
| `xuid()` | 网易登录链中的 XUID，可能为空字符串 |
| `environment()` | 网易登录链 environment 字段 |
| `protocolVersion()` | 网易客户端协议号（819 / 860 / 898） |
| `singleChain()` | 是否使用单段（relay）证书链登录 |
| `issuedAt()` | 网易登录链签发时间 |

## 6. 生命周期

- API 在 GeyserRefine 启动/重载时安装；如果没有安装，`isAvailable()` 返回 `false`。
- 认证成功后才注册玩家；断开时自动移除。
- `NeteasePlayerInfo` 不可变，可以安全跨线程读取。

## 7. 版本兼容

- `GeyserRefineApi.API_VERSION` 是二进制 API 版本，当前为 `1`。
- GeyserRefine 要求 **Geyser 2.12.1+**。
