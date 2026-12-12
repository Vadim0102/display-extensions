# Display Extensions

Display Extensions adds configurable collision shapes for Minecraft block and item display entities. It supports transformed and scaled displays.

## Features

- Configurable collisions for block and item displays.
- Collision shapes for scaled, rotated, and translated displays. Rotated shapes are decomposed into smaller collision boxes to avoid using the full axis-aligned bounding cuboid.
- Per-entity collision opt-out using a persistent entity command tag.
- Separate player and non-player entity collision switches.
- Fabric server-to-client synchronization for the collision opt-out flag.

## Per-entity collision flag

Add the generic `no_collision` entity command tag to disable this mod's collision for a display. Entity command tags are stored in the entity's `Tags` NBT list and persist with the entity:

```mcfunction
/tag @e[type=minecraft:block_display,limit=1] add no_collision
```

The mod also recognizes `no-collision`, `disable_collision`, `collision_disabled`, and `collision:disabled`. The creative-mode right-click toggle writes `no_collision`.

Vanilla does not synchronize entity command tags to clients. A Fabric server with this mod sends the flag automatically. A plugin or a non-Fabric server (including Minestom) can send the same clientbound custom payload itself; the server does not need Fabric or a dependency on this project. The client must have Display Extensions installed.

### Plugin and Minestom servers

Send a play-state custom/plugin message on channel `entity_collision:sync` to each player tracking the display entity. Its payload is exactly five bytes:

| Offset | Type | Meaning |
|---|---|---|
| 0–3 | Signed 32-bit big-endian integer | Entity network ID used by the client |
| 4 | Boolean byte (`0` or `1`) | `1` disables collisions; `0` enables them |

Example for current Minestom APIs:

```java
import net.minestom.server.entity.Entity;
import net.minestom.server.entity.Player;

import java.nio.ByteBuffer;

static void sendCollisionFlag(Entity display, boolean disabled) {
    byte[] data = ByteBuffer.allocate(5)
            .putInt(display.getEntityId())
            .put((byte) (disabled ? 1 : 0))
            .array();

    for (Player viewer : display.getViewers()) {
        viewer.sendPluginMessage("entity_collision:sync", data);
    }
}
```

Call it with `true` to disable collision and `false` to re-enable it. Send the initial state when a player starts tracking the entity (after or alongside its spawn), and send it again whenever the state changes. Use the entity's network ID, not its UUID. If the server needs the setting to survive restarts, persist the boolean in the plugin's own entity data; the custom payload only synchronizes it to clients. Adding `no_collision` to server-side entity NBT alone is not enough, because vanilla does not send command tags to clients.

For other plugin APIs, send a clientbound play custom payload with that channel identifier and the five-byte body above. This project has no Minestom dependency.

## Configuration

Edit `blockDisplayCollisions` and `itemDisplayCollisions` to enable collision shapes, and `playerCollisions` / `otherEntityCollisions` to choose which entities collide with displays. All four settings default to `true`. These options are read when the game starts.

The configuration file is `config/display-extensions.json`.
When Mod Menu and Cloth Config are installed, open the mod's entry in Mod Menu to edit the same settings.

```json
{
  "blockDisplayCollisions": true,
  "itemDisplayCollisions": true,
  "playerCollisions": true,
  "otherEntityCollisions": false
}
```

In this example, players collide with displays, while mobs and other non-player entities pass through them.

## Development

Start the Fabric test client with:

```powershell
.\gradlew.bat runClient
```

For repeated Gradle rebuilds while source files change:

```powershell
.\gradlew.bat runClient --continuous
```

Java class hot swapping depends on IDE/JVM support and is not a Fabric-supported live-reload mechanism. Restart the development client to fully reload entrypoints or mixins.

## Compatibility

This checkout targets **Minecraft 26.2 and newer** with Fabric and requires Java 25 or newer.

Install Fabric Loader and Fabric API on the client. On a Fabric server, install the mod there for automatic flag synchronization. On a non-Fabric server, use the custom payload integration above instead.

## License

Licensed under Apache-2.0. See the project sources and the upstream repository for attribution and license details.
