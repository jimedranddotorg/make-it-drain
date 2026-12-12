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

1. **World-Creation GameRule Toggle (`ON/OFF`):**
   - Register a custom boolean `GameRules.Key<GameRules.BooleanValue>` (e.g., `worldgenNoFluidsOrSnow`, default `true` / `ON`) visible in the **Create New World -> Game Rules** screen so players can toggle the mod ON or OFF before generating a map.
   - Read this GameRule safely from `ServerLevel` / `WorldGenRegion` (fallback to `true` during early chunk setup if level access is unavailable). When set to `false` (`OFF`), skip all worldgen replacements and mob suppression.

2. **No Runtime Block-Placement Blocking:**
   - Do NOT cancel `BlockEvent` or scan chunks in `ServerTickEvent`. Water/lava buckets (in Creative or Survival), dispensers, ice, and snow placed after generation must function 100% normally.

3. **Hook Into Chunk Generation Safely:**
   - Intercept terrain generation after features/carvers/structures are placed and before `ChunkStatus.FULL` (e.g., via a SpongePowered `@Mixin` targeting `NoiseBasedChunkGenerator` or `ChunkMap` post-feature processing on `ProtoChunk` / `LevelChunkSection`).
   - Never call `Level#getBlockState()` during chunk generation to avoid `ChunkStatus` circular deadlocks; iterate directly over `LevelChunkSection` palette/blocks.
   - Update blocks silently via `section.setBlockState(x, y, z, newState, false)` without triggering neighbor updates or fluid scheduling.

4. **Structure & Piece Inspection (Villages, Igloos, Dams, Ocean Structures):**
   - Inspect `chunk.getAllStarts()` and iterate through individual `StructurePiece` bounding boxes (`piece.getBoundingBox()`) as well as overall `StructureStart` bounding boxes:
     - **Snow-to-Stone-Brick Structures:** Identify pieces belonging to `#minecraft:village`, `minecraft:igloo`, and other snowy/frozen surface structures (e.g., pillager outposts / trail ruins in snowy biomes). Any block inside these structure bounding boxes that is `snow`, `snow_block`, or `powder_snow` must be replaced with `Blocks.STONE_BRICKS.defaultBlockState()`.
     - **Preserved Water Structures (Farms, Fishermen, Dams):** Keep water intact ONLY when `pos` is inside a structure piece whose template/piece identifier corresponds to village farms (`farm`), village fishers/fishermen (`fisher`), or dam structures (`dam`, including mod-added dam structures if present).
     - **Wiped-Out Ocean & Nether Structures:** Do NOT protect ocean monuments, ocean ruins, shipwrecks, underwater caves, desert wells, or Nether fortresses/bastions—drain all sea water, underground aquifers, and Nether lava completely even inside those structures.

5. **Block Replacement Rules (All Dimensions: Overworld, Nether, End):**
   - **Water & Lava (Complete Sea, Aquifer & Nether Drain):**
     - Replace `minecraft:water` and `minecraft:lava` with `Blocks.AIR.defaultBlockState()` everywhere—including entire oceans/seas, rivers, underground water lines/aquifers, and Nether lava oceans/spouts—EXCEPT inside the preserved farm, fisherman, and dam structure pieces.
   - **Ice Removal (Global):**
     - Replace `minecraft:ice`, `minecraft:packed_ice`, `minecraft:blue_ice`, and `minecraft:frosted_ice` with `Blocks.AIR.defaultBlockState()` everywhere (including inside structures and frozen oceans).
   - **Snow Removal & Snowy Grass Conversion:**
     - Inside Snow-to-Stone-Brick structures (villages, igloos, etc.): replace `snow`, `snow_block`, and `powder_snow` with `Blocks.STONE_BRICKS.defaultBlockState()`.
     - Outside those structures (in snowy/freezing biomes and everywhere else): replace `snow`, `snow_block`, and `powder_snow` with `Blocks.AIR.defaultBlockState()`.
     - **Snowy Grass Fix:** Whenever a snow layer (`minecraft:snow`) is removed above a `Blocks.GRASS_BLOCK` (or whenever a `GRASS_BLOCK` has `BlockStateProperties.SNOWY == true`), set that grass block to normal `Blocks.GRASS_BLOCK.defaultBlockState().setValue(GrassBlock.SNOWY, false)` so no white/snowy grass textures remain.
   - **Gravel Replacement:**
     - Replace `minecraft:gravel` with `Blocks.STONE.defaultBlockState()` (or `Blocks.DEEPSLATE.defaultBlockState()` when `y .mixins.json"`) and `build.gradle`.
3. Implement the GameRule registration, chunk-section worldgen replacement logic, and Guardian event/mixin handlers.
4. Run `./gradlew build` using `@gradle` rules, fixing any compilation or mapping errors until the `.jar` builds cleanly in `build/libs/`.
