You are building a standalone NeoForge 1.21.1 mod (Java 21) from scratch with zero third-party helper mods.

### Active Skills to Apply:
- Apply `@minecraft-world-generation` for Minecraft 1.21.1 worldgen pipeline rules, chunk stages, and structure checks.
- Apply `@minecraft-modding` for inspecting vanilla classes and structuring the mod cleanly.
- Apply `@java-21` for Java 21 syntax, pattern matching, and null-safe collections.
- Apply `@gradle` to configure `build.gradle`, dependencies, and verify compilation via `./gradlew build`.

### Target Environment & Strict Loader Constraints:
- **Minecraft Version:** 1.21.1
- **Mod Loader:** NeoForge `21.1.x` (Use `net.neoforged.*` packages and `META-INF/neoforge.mods.toml` ONLY—do NOT use legacy `net.minecraftforge` or Fabric APIs).
- **Mappings & Java:** Official Mojang Mappings, Java 21.

### Core Mod Behavior (Worldgen-Only Block Removal):
1. **No Runtime Tick/Event Blocking:**
   - Do NOT cancel `BlockEvent` or scan chunks in `ServerTickEvent`. Water buckets, lava buckets, ice blocks, snow, and gravel placed by players or dispensers at runtime must work 100% normally.
2. **Hook Into Chunk Generation Safely:**
   - Intercept terrain generation after features/carvers are placed and before `ChunkStatus.FULL` (e.g., via a SpongePowered `@Mixin` targeting `NoiseBasedChunkGenerator` or `ChunkMap` post-feature processing on `ProtoChunk` / `LevelChunkSection`).
   - Never call `Level#getBlockState()` during chunk generation to avoid `ChunkStatus` circular deadlocks; iterate directly over the chunk's `LevelChunkSection` palette/blocks.
3. **Target Blocks to Replace (All Dimensions: Overworld, Nether, End):**
   - Replace with `Blocks.AIR.defaultBlockState()`:
     - `minecraft:water`, `minecraft:lava`
     - `minecraft:snow`, `minecraft:snow_block`, `minecraft:powder_snow`
     - `minecraft:ice`, `minecraft:packed_ice`, `minecraft:blue_ice`, `minecraft:frosted_ice`
   - Replace with `Blocks.STONE.defaultBlockState()` (or `Blocks.DEEPSLATE.defaultBlockState()` when `y < 0`):
     - `minecraft:gravel`
4. **Village Well & Structure Preservation:**
   - Inspect the chunk's structure starts (`chunk.getAllStarts()`).
   - Filter for any structure holder tagged with `StructureTags.VILLAGE` (`#minecraft:village`).
   - Collect the `BoundingBox` of each matching village `StructureStart`. If a block's `BlockPos` is inside any village bounding box (`box.isInside(pos)`), skip replacing that block so village wells and farm water stay intact, while desert wells, ocean monuments, and Nether fortress lava spouts are wiped out.
5. **No Neighbor Update Cascades:**
   - Update blocks silently inside the `LevelChunkSection` (`section.setBlockState(x, y, z, newState, false)`) without triggering neighbor block updates or fluid scheduling during generation.

### Execution & Verification Loop:
1. Inspect the existing NeoForge MDK `build.gradle` and `neoforge.mods.toml` first.
2. Register the Mixin config in `neoforge.mods.toml` (`[[mixins]] config = "<modid>.mixins.json"`) and `build.gradle`.
3. Implement the worldgen replacement logic and run `./gradlew build` using `@gradle` rules, fixing any compilation or mapping errors until the `.jar` builds cleanly in `build/libs/`.
