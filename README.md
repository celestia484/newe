# Return by Death (NeoForge, Minecraft 26.3)

When you would die, the mod cancels the death and rewinds *you* to your last checkpoint:
position, dimension, health, hunger and (optionally) inventory. Experience is kept, because only you remember.

## Checkpoints
- Autosave every `autosaveSeconds` (default 300) while standing somewhere safe
- On waking up from a bed
- On login (if none exists)
- Manually with `/returnbydeath save`
- `/returnbydeath status` shows your checkpoint

A Totem of Undying still triggers first. If the same checkpoint kills you `maxReturnsPerCheckpoint`
times in a row (default 3), it is discarded and you die normally, so no infinite loops.

Config: `serverconfig/returnbydeath-server.toml` in the world folder.

## Building
Requires Java 25.

1. Easiest: take the official NeoForge 26.3 ModDevGradle MDK (github.com/NeoForgeMDKs) so you get the Gradle wrapper,
   then copy `src/`, `build.gradle` and `gradle.properties` from this project over it.
2. Or run `gradle wrapper --gradle-version 9.1.0` in this folder (needs Gradle installed), then `./gradlew build`.
3. The jar ends up in `build/libs/`.

Before building, check `neo_version` in `gradle.properties` against the newest 26.3.x build at
projects.neoforged.net/neoforged/neoforge.

## Known limits
- Checkpoints live in memory only; they are cleared on logout and server restart.
- The world itself is not rewound (blocks, mobs, time), only the player.
- Untested against a real 26.3 build, see notes in the chat.
