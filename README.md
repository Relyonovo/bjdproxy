# bjdproxy

> 本文档由 AI 生成，未经人工审查。

布吉岛（Minecraft Java 1.21.11）本机进服代理，供 FoldCraftLauncher 的网易脱盒分支调用。

## 作用

在 127.0.0.1 监听一个 Minecraft 服务端端口，客户端（FCL 的 1.21.11 实例）连进来后：

1. 接管登录流程，用网易账号会话完成 Yggdrasil `joinServer`（1.21.11 指纹）；
2. 转发到 `pc.bjdmc.net:25565`；
3. 加载 1.21.11 的 Base 与 Heypixel 协议插件，回应正常对局所需的反作弊协议消息。

代理不加载网易 Windows Native DLL，也不修改客户端，不伪造客户端本体。
所有监听只在 127.0.0.1。

## 来源

协议与拦截器实现来自 [MC20018qwq/Codexus.Java](https://github.com/MC20018qwq/Codexus.Java)（AGPL-3.0）。
本仓库只保留代理需要的模块（`csharpsup` / `development-sdk` / `cipher` / `interceptors` /
`plugin-base12111` / `plugin-heypixel`），并做三处改动：

- Linux/Android 下端口探测改为绑定探测（原实现依赖 Windows `netstat`）；
- 代理只绑定 `127.0.0.1`，UDP 局域网广播失败时降级；
- CRC salt / 启动器版本 / BootstrapMd5 可由启动方通过系统属性覆盖（`codexus.crcSalt`、
  `codexus.launcherVersion`、`codexus.bootstrapMd5`）。

`host` 模块的 `bjd.Main` 是本仓库新增的入口。

## 构建

需要 JDK 25：

```bash
./gradlew :host:fatJar
```

产物：`host/build/libs/bjdproxy-all.jar`。

## 使用

```bash
java -jar bjdproxy-all.jar config.json
```

`config.json`：

```json
{
  "userId": "网易账号 entity id",
  "token": "进服 token",
  "gameId": "4661334467366178884",
  "gameVersion": "1.21.11",
  "mods": "{\"mods\":[]}",
  "roleName": "角色名",
  "serverName": "布吉岛·新玩法上线",
  "host": "pc.bjdmc.net",
  "port": 25565,
  "listenPort": 35565,
  "crcSalt": "当前 CRC salt",
  "launcherVersion": "当前启动器版本"
}
```

启动后标准输出打印 `BJD_PROXY_PORT=<端口>`。工作目录下需要 `.game_cache/GameMods/<gameId>/`
与 `.game_cache/Game/<gameId>/.minecraft/mods/` 下的 1.21.11 客户端 mod，用于反作弊指纹。

## 许可

本仓库沿用上游 AGPL-3.0（见 `LICENSE`）。
