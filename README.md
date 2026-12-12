# Make It Drain

![Minecraft 1.21.1](https://img.shields.io/badge/Minecraft-1.21.1-62B47A?logo=minecraft&logoColor=white)
![NeoForge 21.1.x](https://img.shields.io/badge/NeoForge-21.1.x-E07A5F)
![Java 21](https://img.shields.io/badge/Java-21-5382A1)
![License GPL-2.0-or-later](https://img.shields.io/badge/License-GPL--2.0--or--later-blue.svg)

A standalone **NeoForge 1.21.1** world-generation mod (Java 21, zero external dependencies) that completely drains oceans, rivers, underground aquifers, Nether lava seas, ice, and snow during chunk generation—while keeping runtime block and bucket placement 100% intact.

## Behavior Overview

| Target | Outside Structures | Snowy Structures (`village`, `igloo`, `pillager_outpost`, `trail_ruins`, etc.) | Preserved Water Pieces (`farm`, `fisher`, `dam`) |
| --- | --- | --- | --- |
| **Water & Lava** (incl. waterlogged blocks) | Drained to `air` across Overworld, Nether & End (including ocean monuments, ocean ruins, shipwrecks, desert wells, Nether fortresses & bastions) | Drained to `air` | **Preserved** (water kept intact) |
| **Ice** (`ice`, `packed_ice`, `blue_ice`, `frosted_ice`) | Removed to `air` | Removed to `air` | Removed to `air` |
| **Snow** (`snow`, `snow_block`, `powder_snow`) | Removed to `air` | Replaced with `stone_bricks` | Removed to `air` (or `stone_bricks` if snowy structure) |
| **Snowy Grass / Podzol / Mycelium** | `snowy=true` cleared to `snowy=false` | `snowy=true` cleared to `snowy=false` | `snowy=true` cleared to `snowy=false` |
| **Gravel** | Replaced with `stone` (`y >= 0`) or `deepslate` (`y < 0`) | Replaced with `stone` (`y >= 0`) or `deepslate` (`y < 0`) | Replaced with `stone` (`y >= 0`) or `deepslate` (`y < 0`) |
| **Guardians & Elder Guardians** | All spawns blocked while GameRule is `true` | — | — |

## Features

- **World-Creation GameRule Toggle (`ON` / `OFF`)**
  - Registers the `worldgenNoFluidsOrSnow` boolean GameRule (default: `true` / `ON`), configurable directly in **Create New World → Game Rules** before generating a map, or toggled at runtime with `/gamerule`.
  - When set to `false` (`OFF`), all worldgen replacements and Guardian suppression are skipped.
- **Worldgen-Only Operation (Zero Runtime Blocking)**
  - Operates directly on `LevelChunkSection` data during chunk generation (`applyBiomeDecoration` and pre-`initializeLight`) without triggering neighbor update cascades, `BlockEvent` cancellations, or `ServerTickEvent` chunk scans.
  - Water buckets, lava buckets, dispensers, ice, and snow placed after generation work normally in both Survival and Creative.
- **Structure-Aware Conversion & Preservation**
  - **Snow-to-Stone-Brick Structures:** Replaces `snow`, `snow_block`, and `powder_snow` inside `#minecraft:village`, `minecraft:igloo`, `minecraft:pillager_outpost`, `minecraft:trail_ruins`, and other snowy/frozen surface structures with `stone_bricks`.
  - **Preserved Water Structures:** Keeps water intact inside structure pieces whose template or piece identifier matches village farms (`farm`), village fishermen cottages (`fisher`), or dam structures (`dam`, including mod-added dams).
  - **Drained Ocean & Nether Structures:** Ocean monuments, ocean ruins, shipwrecks, underwater caves, desert wells, Nether fortresses, and bastion remnants are drained completely.
- **Snowy Grass Fix**
  - Automatically clears `snowy=true` on `grass_block`, `podzol`, and `mycelium` so no white/snowy grass textures remain after snow is removed.
- **Guardian & Elder Guardian Spawn Suppression**
  - Blocks all `Guardian` and `ElderGuardian` spawns (natural spawns, Ocean Monument generation, spawners, spawn eggs, and commands) while `worldgenNoFluidsOrSnow` is `true`.

## Requirements

- **Minecraft:** `1.21.1`
- **Mod Loader:** NeoForge `21.1.x` (built against `21.1.77`)
- **Java:** Java 21
- **Dependencies:** None (standalone)

## Installation

1. Install [NeoForge](https://neoforged.net/) for Minecraft `1.21.1`.
2. Download the latest `makeitdrain-neoforge-1.21.1-*.jar` from [GitHub Releases](https://github.com/jimedranddotorg/make-it-drain/releases) (or build from source below).
3. Drop the `.jar` file into your Minecraft instance's `mods/` directory.
4. Launch the game and create a new world (optionally toggle the mod in **Create New World → Game Rules**).

## Configuration

| GameRule | Type | Default | Description |
| --- | --- | --- | --- |
| `worldgenNoFluidsOrSnow` | Boolean | `true` | Enables or disables worldgen draining, snow-to-stone-brick conversion, gravel replacement, and Guardian/Elder Guardian spawn suppression. |

To toggle in an existing world (applies to newly generated chunks and Guardian spawns):

```mcfunction
/gamerule worldgenNoFluidsOrSnow false
/gamerule worldgenNoFluidsOrSnow true
```

## Building from Source

Ensure **Java 21** is installed, then run:

```bash
./gradlew build
```

The compiled mod JAR is written to `build/libs/` using the rolling version format:

```text
build/libs/makeitdrain-neoforge-1.21.1-<yyMMdd>-<git-hash>.jar
```

## Rolling Releases

This project uses rolling releases versioned as `<yyMMdd>-<short-sha>` (UTC date + 6-character Git commit hash). Releases are triggered manually via GitHub Actions (**Actions → Release → Run workflow**), which builds the mod JAR with the matching rolling version and publishes a GitHub Release with auto-generated release notes based on the changes since the previous release.

## License

This project is licensed under the **GNU General Public License v2.0 or later (`GPL-2.0-or-later`)**. See the [LICENSE](LICENSE) file for the full license text.

## Author

- **James Ed Randson** `<jimedrand@opensuse.org>`
