# Make It Drain

[![Modrinth](https://img.shields.io/badge/Modrinth-Make%20It%20Drain-1BD96A?logo=modrinth&logoColor=white)](https://modrinth.com/mod/makeitdrain)
![Minecraft 1.20.4 - 26.4](https://img.shields.io/badge/Minecraft-1.20.4%20%7C%201.20.6%20%7C%201.21.1--1.21.11%20%7C%2026.1.2--26.4-62B47A?logo=minecraft&logoColor=white)
![NeoForge](https://img.shields.io/badge/Mod%20Loader-NeoForge-E07A5F)
![License GPL-2.0-or-later](https://img.shields.io/badge/License-GPL--2.0--or--later-blue.svg)

A standalone **NeoForge** world-generation mod (zero external dependencies) supporting **17 Minecraft versions** (`1.20.4`, `1.20.6`, `1.21.1`–`1.21.11`, and `26.1.2`–`26.4`) that completely drains oceans, rivers, underground aquifers, Nether lava seas, ice, snow, and underwater corals during chunk generation—while keeping runtime block and bucket placement 100% intact.

## Behavior Overview

| Target | Worldgen Terrain & Unprotected Structures | Structure-Placed Blocks (`StructureTemplate` / `StructurePiece`) | Preserved Water Pieces (`farm`, `fisher`, `well`, `fountain`, `dam`) |
| --- | --- | --- | --- |
| **Water & Lava** (incl. waterlogged blocks) | Drained to `air` across Overworld, Nether & End (including ocean monuments, ocean ruins, shipwrecks, desert wells, aquifers, Nether fortresses & bastions) | Drained to `air` | **Preserved** (water kept intact) |
| **Underwater Flora & Corals** (`kelp`, `seagrass`, `bubble_column`, `#corals`, `#coral_plants`, `#wall_corals`, `#coral_blocks`, `sea_pickle`) | Removed to `air` | Removed to `air` | **Preserved** |
| **Ice** (`ice`, `packed_ice`, `blue_ice`, `frosted_ice`) | Removed to `air` | Removed to `air` | Removed to `air` |
| **Snow Blocks** (`snow_block`, `powder_snow`) | Removed to `air` | Replaced with `stone_bricks` | Replaced with `stone_bricks` if placed by structure |
| **Thin Snow Layers** (`snow`) | Removed to `air` | Removed to `air` | Removed to `air` |
| **Snowy Grass / Podzol / Mycelium** | `snowy=true` cleared to `snowy=false` | `snowy=true` cleared to `snowy=false` | `snowy=true` cleared to `snowy=false` |
| **Gravel** (`suspicious_gravel` untouched) | `netherrack` in Nether, `deepslate` (`y < 0`), `stone` (`y >= 0`) | Same | Same |
| **Guardians & Elder Guardians** | `NATURAL`, `CHUNK_GENERATION`, and `STRUCTURE` spawns blocked while GameRule is `true` (spawn eggs, `/summon`, and dispensers still work) | — | — |

## Features

- **Two Independent World-Creation GameRule Toggles (`ON` / `OFF`)**
  - `worldgenNoFluidsOrSnow` (`makeitdrain:worldgen_no_fluids_or_snow` on `1.21.11+`, default `true`): toggles all worldgen fluid/ice/snow/coral/gravel replacement and natural/structure Guardian suppression.
  - `noSnowOrIceWeather` (`makeitdrain:no_snow_or_ice_weather` on `1.21.11+`, default `true`): cancels `ServerLevel#tickPrecipitation` so weather does not freeze preserved water or deposit new snow in snowy/frozen biomes; turn `OFF` for 100% unmodified vanilla weather.
- **No Runtime Block-Placement Blocking**
  - Never cancels `BlockEvent` or scans chunks in `ServerTickEvent`. Water/lava buckets, dispensers, ice, and snow placed after generation work 100% normally in both Survival and Creative.
- **Structure-Only Snow → Stone Bricks**
  - Intercepts `StructureTemplate#processBlockInfos` and `StructurePiece#placeBlock` on `WorldGenRegion` so **only** structural `snow_block` and `powder_snow` placed by structures (igloos, snowy villages, etc.) become `stone_bricks`—never random terrain snow or snowfall.
- **Cross-Chunk Frozen Biome & Fluid-Tick Cleanup**
  - Drains after features, before lighting, and before full chunk promotion while pruning stale `ProtoChunk` fluid ticks so cross-chunk icebergs and falling water never remain.
- **Preserved Village & Dam Water**
  - Keeps water intact inside structure pieces matching village `farm`, `fisher`, `well`, `fountain`, or word-bounded `dam`/`dams` (including mod-added dams).

## Supported Versions (NeoForge)

| Era | Minecraft Versions | Java Toolchain |
| --- | --- | --- |
| **1.20.x** | `1.20.4`, `1.20.6` | Java 17 (`1.20.4`), Java 21 (`1.20.6`) |
| **1.21.x** | `1.21.1`, `1.21.2`, `1.21.3`, `1.21.4`, `1.21.5`, `1.21.6`, `1.21.7`, `1.21.8`, `1.21.9`, `1.21.10`, `1.21.11` | Java 21 |
| **26.x** | `26.1.2`, `26.2`, `26.3`, `26.4` *(beta)* | Java 25 |

## Installation

1. Install [NeoForge](https://neoforged.net/) for your Minecraft version.
2. Download the matching `makeitdrain-neoforge-<mc>-<ver>.jar` from [Modrinth](https://modrinth.com/mod/makeitdrain) or [GitHub Releases](https://github.com/jimedranddotorg/make-it-drain/releases).
3. Drop the `.jar` file into your instance's `mods/` directory.
4. Create a new world (both GameRules can be toggled in **Create New World → Game Rules** or at runtime with `/gamerule`).

## Configuration

| GameRule (`<= 1.21.10`) | GameRule (`>= 1.21.11`) | Default | Description |
| --- | --- | --- | --- |
| `worldgenNoFluidsOrSnow` | `makeitdrain:worldgen_no_fluids_or_snow` | `true` | Enables/disables worldgen draining, structure snow→stone-bricks, coral & gravel replacement, and natural/structure Guardian suppression. |
| `noSnowOrIceWeather` | `makeitdrain:no_snow_or_ice_weather` | `true` | Prevents weather snowfall and freezing in snowy/frozen biomes. Set to `false` for 100% unmodified vanilla weather. |

## Building from Source (Stonecutter)

This repository uses **Stonecutter `0.9.8`** (`1.21.1` is the canonical `vcsVersion`). With Java 17, 21, and 25 toolchains available (or auto-provisioned via Foojay):

```bash
# Build and test a single version
./gradlew :1.21.1:build

# Build and test all 17 NeoForge versions
./gradlew build
```

Built JARs are written to `versions/<mc>/build/libs/makeitdrain-neoforge-<mc>-<yyMMdd>-<git-hash>.jar`.

## Rolling Releases

Releases are triggered manually via GitHub Actions (**Actions → Release → Run workflow**), which builds all 17 NeoForge versions in a 4-way parallel matrix, publishes all JARs to a GitHub Release, and uploads every version to [Modrinth](https://modrinth.com/mod/makeitdrain).

## AI Usage Disclosure

In accordance with [Modrinth's Disclosure and Usage of AI Policy](https://support.modrinth.com/en/articles/16551575-disclosure-and-usage-of-ai), a substantial portion of this project's Java source code, multi-version Stonecutter setup, documentation, and release workflow was developed with generative AI assistance under human direction, design decisions, and in-game testing. No AI-generated images, icons, or visual assets are included in this project or its Modrinth page, and the Modrinth listing is configured as **Unlisted**.

## License

Licensed under the **GNU General Public License v2.0 or later (`GPL-2.0-or-later`)**. See [LICENSE](LICENSE).

## Author

- **James Ed Randson** `<jimedrand@opensuse.org>`
