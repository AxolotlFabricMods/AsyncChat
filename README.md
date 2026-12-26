<p align="center">
  <img src="src/main/resources/assets/asyncchat/icon.png" alt="AsyncChat" width="128">
</p>

<h1 align="center">AsyncChat</h1>

<p align="center">
  A server-side Fabric mod that keeps chat responsive when the Minecraft server thread stalls.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-26.2--26.4.1-5b7f3a?style=flat-square" alt="Minecraft 26.2–26.4.1">
  <img src="https://img.shields.io/badge/Loader-Fabric-d6a85d?style=flat-square" alt="Fabric Loader">
  <img src="https://img.shields.io/badge/Java-25-b07219?style=flat-square" alt="Java 25">
</p>

## Features

- **Async chat pipeline**: chat messages are processed off the main thread (filtering, cooldown, formatting).
- **Emergency fallback channel**: when the main thread stops ticking, chat is intercepted directly in the Netty pipeline and sent as simplified system chat to all connected players without waiting for the server thread.
- **Thread-safe player/connection registry**: normal join/leave events plus Netty channel cleanup keep emergency broadcasts accurate.
- **Config file**: `config/asyncchat.json`, hot-reloadable via `/asyncchat reload`.
- **Commands**: `/asyncchat status`, `/asyncchat reload`.

## Requirements

- Minecraft `26.2` – `26.4.1`
- Fabric Loader `0.20.1`
- Fabric API `0.170.0+26.4.1` (or a matching Fabric API build for your game version)
- Java 25

## Build

```bash
./gradlew build
```

The built jar is in `build/libs/asyncchat-<version>.jar`.

## Usage

Put the jar in your server's `mods` folder and start the server. A default config is generated at `config/asyncchat.json`.

### Config

```json
{
  "enabled": true,
  "normalThreads": 2,
  "normalQueueSize": 1024,
  "emergencyThreads": 1,
  "emergencyQueueSize": 128,
  "stuckThresholdMs": 1000,
  "watchdogIntervalMs": 200,
  "format": "<%player%> %message%",
  "filters": [],
  "cooldownSeconds": 1.0,
  "logChat": false
}
```

| Key | Description |
|---|---|
| `enabled` | Master switch. |
| `normalThreads` | Threads for normal async chat processing. |
| `normalQueueSize` | Max queued normal messages; excess is dropped. |
| `emergencyThreads` | Threads for emergency chat processing. |
| `emergencyQueueSize` | Max queued emergency messages; excess is dropped. |
| `stuckThresholdMs` | Main-thread idle time before emergency chat mode activates. |
| `watchdogIntervalMs` | Watchdog polling interval. |
| `format` | Chat format. `%player%` and `%message%` are replaced; `&` color codes are supported. |
| `filters` | List of blocked words/phrases (case-insensitive substring). |
| `cooldownSeconds` | Per-player chat cooldown. |
| `logChat` | Logs chat to the server console. |

## Commands

- `/asyncchat status` — shows current mode and tracked connections.
- `/asyncchat reload` — reloads `config/asyncchat.json` (requires admin permission).

## How it works

### Normal mode

1. `ServerMessageEvents.ALLOW_CHAT_MESSAGE` captures player chat on the main thread and returns `false` so vanilla broadcasting is deferred.
2. A `ChatContext` is submitted to a bounded worker pool.
3. Cooldown, filter and format processors run off-thread.
4. The result is scheduled back to the server thread and broadcast through `PlayerList.broadcastChatMessage`.

### Emergency mode

1. A watchdog records the last main-thread `ServerTickEvents.END_SERVER_TICK`.
2. If the main thread is idle longer than `stuckThresholdMs`, the mod enters `DEGRADED` mode.
3. A Mixin adds `ChatPacketInterceptor` before the vanilla `packet_handler` in every Netty pipeline.
4. In degraded mode, `ServerboundChatPacket` is consumed on the Netty thread and submitted to the emergency pool.
5. The emergency pipeline runs and sends `ClientboundSystemChatPacket` directly through each player's `Connection.send(...)`, which queues the packet on the Netty event loop — no main thread required.

When the main thread ticks again, the mod switches back to normal mode.

## Limitations

- Emergency chat is deliberately simplified: it is not signed chat and does not run through Fabric message events.
- Players who are not fully connected before a main-thread hang cannot join during it.
- If the native server watchdog kills a truly hung main thread, no mod can continue running; emergency chat works while the process is alive and Netty threads are still scheduled.
- The server may still appear frozen for non-chat operations while the main thread is stuck.

## Project structure

```text
src/main/java/org/coffeepop/asyncchat/
├── Asyncchat.java                 # Mod initializer / wiring
├── chat/                          # ChatContext, pipeline, processor interface
├── command/                       # /asyncchat commands
├── config/                        # AsyncChatConfig + ConfigManager
├── core/                          # Executors + main-thread monitor
├── dispatcher/                    # Normal/emergency broadcasters
├── event/                         # Fabric event listeners
├── mixin/                         # Connection/PlayerRegistry accessors
├── network/                       # Player registry + Netty interceptor
└── processor/                     # Filter, cooldown, format
```
