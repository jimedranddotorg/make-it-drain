You are building a standalone NeoForge 1.21.1 mod (Java 21) from scratch with zero third-party helper mods.

### Active Skills to Apply (Ignore this if it is done):
- Apply `@minecraft-world-generation` for Minecraft 1.21.1 worldgen pipeline rules, chunk stages, structure pieces, and biome tags.
- Apply `@minecraft-modding` for inspecting vanilla classes, registering GameRules, and structuring the mod cleanly.
- Apply `@java-21` for Java 21 syntax, pattern matching, and null-safe collections.
- Apply `@gradle` to configure `build.gradle`, dependencies, and verify compilation via `./gradlew build`.

### Target Environment & Strict Loader Constraints:
- **Minecraft Version:** 1.21.1
- **Mod Loader:** NeoForge `21.1.x` (Use `net.neoforged.*` packages and `META-INF/neoforge.mods.toml` ONLY—do NOT use legacy `net.minecraftforge` or Fabric APIs).
- **Mappings & Java:** Official Mojang Mappings, Java 21.

### Core Mod Behavior:

1. **World-Creation GameRule Toggles (`ON/OFF`):**
   - Register two custom boolean `GameRules.Key<GameRules.BooleanValue>` rules visible in the **Create New World -> Game Rules** screen:
     - `worldgenNoFluidsOrSnow` (default `true` / `ON`): toggles worldgen fluid/ice/snow/coral/gravel replacement and Guardian suppression. When `false` (`OFF`), skip all worldgen replacements and mob suppression.
     - `noSnowOrIceWeather` (default `true` / `ON`): toggles weather snowfall/freezing suppression in snowy and frozen biomes. When `false` (`OFF`), vanilla weather (`ServerLevel#tickPrecipitation`) runs 100% unmodified.
   - Read both GameRules safely from `ServerLevel` / `WorldGenRegion` (fallback to `true` during early chunk setup if level access is unavailable).

2. **No Runtime Block-Placement Blocking:**
   - Do NOT cancel `BlockEvent` or scan chunks in `ServerTickEvent`. Water/lava buckets (in Creative or Survival), dispensers, ice, and snow placed after generation must function 100% normally.

3. **Hook Into Chunk Generation Safely:**
   - Intercept terrain generation after features/carvers/structures are placed and before `ChunkStatus.FULL` (e.g., via a SpongePowered `@Mixin` targeting `NoiseBasedChunkGenerator` or `ChunkMap` post-feature processing on `ProtoChunk` / `LevelChunkSection`).
   - Never call `Level#getBlockState()` during chunk generation to avoid `ChunkStatus` circular deadlocks; iterate directly over `LevelChunkSection` palette/blocks.
   - Update blocks silently via `section.setBlockState(x, y, z, newState, false)` without triggering neighbor updates or fluid scheduling.

4. **Structure & Piece Inspection (Villages, Igloos, Dams, Ocean Structures):**
   - **Structure-Only Snow-to-Stone-Brick Replacement:** Intercept structure block placement during worldgen (`StructureTemplate` / `StructurePiece` on `WorldGenRegion`) so ONLY structural `snow_block` and `powder_snow` placed by structures become `Blocks.STONE_BRICKS.defaultBlockState()`. Thin `minecraft:snow` layers (both inside structures and in terrain/snowfall) and all random terrain snow/powder snow outside structures are replaced with `Blocks.AIR.defaultBlockState()`.
   - **Preserved Water Structures (Farms, Fishermen, Wells, Fountains, Dams):** Inspect `chunk.getAllStarts()` and `chunk.getAllReferences()` and keep water intact ONLY when `pos` is inside a structure piece whose template/piece identifier corresponds to village farms (`farm`), village fishers/fishermen (`fisher`), village wells (`well`), village fountains (`fountain`), or dam structures (`dam` / `dams`, including mod-added dam structures).
   - **Wiped-Out Ocean & Nether Structures:** Do NOT protect ocean monuments, ocean ruins, shipwrecks, underwater caves, desert wells, or Nether fortresses/bastions—drain all sea water, underground aquifers, and Nether lava completely even inside those structures. Run drain passes at `applyBiomeDecoration`, `ChunkStatusTasks.light`, and `ChunkStatusTasks.full`, and clear drained pending fluid ticks on `ProtoChunk` so cross-chunk icebergs and falling water never remain in Frozen biomes.

5. **Block Replacement & Weather Rules (All Dimensions: Overworld, Nether, End):**
   - **Water & Lava (Complete Sea, Aquifer & Nether Drain):**
     - Replace `minecraft:water` and `minecraft:lava` with `Blocks.AIR.defaultBlockState()` everywhere—including entire oceans/seas, rivers, underground water lines/aquifers, and Nether lava oceans/spouts—EXCEPT inside preserved farm, fisherman, well, fountain, and dam structure pieces.
     - Remove underwater flora (`kelp`, `seagrass`, `bubble_column`, `#minecraft:corals`, `#minecraft:coral_plants`, `#minecraft:wall_corals`, `#minecraft:coral_blocks`, `sea_pickle`) and un-waterlog waterlogged blocks outside preserved water pieces.
   - **Ice Removal (Global):**
     - Replace `minecraft:ice`, `minecraft:packed_ice`, `minecraft:blue_ice`, and `minecraft:frosted_ice` with `Blocks.AIR.defaultBlockState()` everywhere (including inside structures and frozen oceans).
   - **Snow Removal & Snowy Grass Conversion:**
     - Structural `snow_block` and `powder_snow` placed by structures become `Blocks.STONE_BRICKS.defaultBlockState()`; thin `snow` layers and all terrain/weather snow become `Blocks.AIR.defaultBlockState()`.
     - **Snowy Grass Fix:** Whenever a block has `BlockStateProperties.SNOWY == true` (`GRASS_BLOCK`, `PODZOL`, `MYCELIUM`), set `SNOWY` to `false` so no white/snowy textures remain.
   - **Weather Freezing/Snowfall Suppression:**
     - Cancel `ServerLevel#tickPrecipitation` only when the dedicated `noSnowOrIceWeather` GameRule is `true` (`ON`) so weather does not freeze preserved water or deposit new snow layers in snowy/frozen biomes; when `noSnowOrIceWeather` is `false` (`OFF`), leave weather 100% unmodified (player/dispenser block placement always remains unaffected).
   - **Gravel Replacement:**
     - Replace `minecraft:gravel` with `Blocks.NETHERRACK.defaultBlockState()` in the Nether, `Blocks.DEEPSLATE.defaultBlockState()` when `y < 0` in other dimensions, and `Blocks.STONE.defaultBlockState()` when `y >= 0`. Leave `minecraft:suspicious_gravel` untouched for archaeology.

6. **Guardian & Elder Guardian Suppression:**
   - Suppress `GUARDIAN` and `ELDER_GUARDIAN` spawns for `NATURAL`, `CHUNK_GENERATION`, and `STRUCTURE` spawn types when the GameRule is enabled, while allowing manual spawn eggs, `/summon`, and dispensers.

### Implementation & Verification Checklist:
1. Configure `META-INF/neoforge.mods.toml`, `makeitdrain.mixins.json`, and `build.gradle`.
2. Implement thread-safe GameRule registration (`FMLCommonSetupEvent#enqueueWork`), structure/weather/chunk-status mixins, `WorldgenDrainer`, `DrainRules`, and `GuardianSuppressionHandler`.
3. Add JUnit 5 unit tests for `DrainRules` and run `./gradlew test build` until all tests pass and the `.jar` builds cleanly in `build/libs/`.
