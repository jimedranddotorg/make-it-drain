package com.makeitdrain.worldgen;

import com.makeitdrain.gamerule.ModGameRules;
import com.makeitdrain.mixin.ProtoChunkTicksAccessor;
import com.makeitdrain.mixin.TemplateStructurePieceAccessor;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
//? if >=1.21.11 {
/*import net.minecraft.resources.Identifier;*/
//?} else {
import net.minecraft.resources.ResourceLocation;
//?}
import net.minecraft.server.level.ServerLevel;
//? if >=1.21 {
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.chunk.status.ChunkStatus;
//?} elif >=1.20.6 {
/*import net.minecraft.world.level.chunk.status.ChunkStatus;*/
//?} else {
/*import net.minecraft.world.level.chunk.ChunkStatus;*/
//?}
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.ticks.ProtoChunkTicks;
import net.minecraft.world.ticks.SavedTick;

public final class WorldgenDrainer {
    private static final EnumSet<Heightmap.Types> HEIGHTMAPS_TO_REPRIME = EnumSet.of(
        Heightmap.Types.WORLD_SURFACE_WG,
        Heightmap.Types.WORLD_SURFACE,
        Heightmap.Types.OCEAN_FLOOR_WG,
        Heightmap.Types.OCEAN_FLOOR,
        Heightmap.Types.MOTION_BLOCKING,
        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES
    );

    private record ChunkKey(ResourceKey<Level> dimension, long chunkPos) {
    }

    private static final ConcurrentHashMap<ChunkKey, List<BoundingBox>> PRESERVED_WATER_CACHE = new ConcurrentHashMap<>();

    private WorldgenDrainer() {
    }

    public static void clearCache() {
        PRESERVED_WATER_CACHE.clear();
    }

    public static void drainAfterFeatures(WorldGenLevel level, ChunkAccess chunk, StructureManager structureManager) {
        if (!ModGameRules.isEnabled(level)) {
            return;
        }

        List<BoundingBox> preservedWaterBoxes = collectPreservedWaterBoxes(level, chunk, structureManager);
        ServerLevel serverLevel = level.getLevel();
        if (!preservedWaterBoxes.isEmpty()) {
            PRESERVED_WATER_CACHE.put(
                new ChunkKey(serverLevel.dimension(), packChunkPos(chunk.getPos())),
                preservedWaterBoxes
            );
        }

        drainChunk(chunk, isNether(serverLevel), preservedWaterBoxes);
    }

    //? if <1.21 {
    /*public static void drainBeforeLight(ServerLevel level, List<ChunkAccess> neighbors, ChunkAccess chunk) {
        if (!ModGameRules.isEnabled(level)) {
            return;
        }
        if (chunk instanceof ImposterProtoChunk || chunk.getStatus().isOrAfter(ChunkStatus.LIGHT)) {
            return;
        }

        ChunkKey key = new ChunkKey(level.dimension(), packChunkPos(chunk.getPos()));
        List<BoundingBox> cached = PRESERVED_WATER_CACHE.get(key);
        List<BoundingBox> preservedWaterBoxes = cached != null
            ? cached
            : collectPreservedWaterBoxesFromNeighbors(level, neighbors, chunk);

        drainChunk(chunk, isNether(level), preservedWaterBoxes);
    }

    public static void drainBeforeFull(ServerLevel level, List<ChunkAccess> neighbors, ChunkAccess chunk) {
        ChunkKey key = new ChunkKey(level.dimension(), packChunkPos(chunk.getPos()));
        List<BoundingBox> cached = PRESERVED_WATER_CACHE.remove(key);
        if (!ModGameRules.isEnabled(level)) {
            return;
        }
        if (chunk instanceof ImposterProtoChunk || chunk.getStatus().isOrAfter(ChunkStatus.FULL)) {
            return;
        }

        List<BoundingBox> preservedWaterBoxes = cached != null
            ? cached
            : collectPreservedWaterBoxesFromNeighbors(level, neighbors, chunk);

        drainChunk(chunk, isNether(level), preservedWaterBoxes);
    }*/
    //?} else {
    public static void drainBeforeLight(
        ServerLevel level,
        StaticCache2D<GenerationChunkHolder> cache,
        ChunkAccess chunk
    ) {
        if (!ModGameRules.isEnabled(level)) {
            return;
        }
        if (chunk instanceof ImposterProtoChunk || chunk.getPersistedStatus().isOrAfter(ChunkStatus.LIGHT)) {
            return;
        }

        ChunkKey key = new ChunkKey(level.dimension(), packChunkPos(chunk.getPos()));
        List<BoundingBox> cached = PRESERVED_WATER_CACHE.get(key);
        List<BoundingBox> preservedWaterBoxes = cached != null
            ? cached
            : collectPreservedWaterBoxesFromCache(level, cache, chunk);

        drainChunk(chunk, isNether(level), preservedWaterBoxes);
    }

    public static void drainBeforeFull(
        ServerLevel level,
        StaticCache2D<GenerationChunkHolder> cache,
        ChunkAccess chunk
    ) {
        ChunkKey key = new ChunkKey(level.dimension(), packChunkPos(chunk.getPos()));
        List<BoundingBox> cached = PRESERVED_WATER_CACHE.remove(key);
        if (!ModGameRules.isEnabled(level)) {
            return;
        }
        if (chunk instanceof ImposterProtoChunk || chunk.getPersistedStatus().isOrAfter(ChunkStatus.FULL)) {
            return;
        }

        List<BoundingBox> preservedWaterBoxes = cached != null
            ? cached
            : collectPreservedWaterBoxesFromCache(level, cache, chunk);

        drainChunk(chunk, isNether(level), preservedWaterBoxes);
    }
    //?}

    private static long packChunkPos(ChunkPos chunkPos) {
        //? if >=26.1 {
        /*return chunkPos.pack();*/
        //?} else {
        return chunkPos.toLong();
        //?}
    }

    private static int chunkX(ChunkPos chunkPos) {
        //? if >=26.1 {
        /*return chunkPos.x();*/
        //?} else {
        return chunkPos.x;
        //?}
    }

    private static int chunkZ(ChunkPos chunkPos) {
        //? if >=26.1 {
        /*return chunkPos.z();*/
        //?} else {
        return chunkPos.z;
        //?}
    }

    private static Registry<Structure> getStructureRegistry(WorldGenLevel level) {
        //? if >=1.21.2 {
        /*return level.registryAccess().lookupOrThrow(Registries.STRUCTURE);*/
        //?} else {
        return level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        //?}
    }

    private static Registry<Structure> getStructureRegistry(ServerLevel level) {
        //? if >=1.21.2 {
        /*return level.registryAccess().lookupOrThrow(Registries.STRUCTURE);*/
        //?} else {
        return level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        //?}
    }

    private static boolean isNether(ServerLevel level) {
        return level.dimension().equals(Level.NETHER);
    }

    private static void drainChunk(ChunkAccess chunk, boolean isNether, List<BoundingBox> preservedWaterBoxes) {
        boolean modified = drainChunkSections(chunk, isNether, preservedWaterBoxes);
        clearDrainedFluidTicks(chunk);
        if (modified) {
            Heightmap.primeHeightmaps(chunk, HEIGHTMAPS_TO_REPRIME);
        }
    }

    private static boolean drainChunkSections(
        ChunkAccess chunk,
        boolean isNether,
        List<BoundingBox> preservedWaterBoxes
    ) {
        LevelChunkSection[] sections = chunk.getSections();
        ChunkPos chunkPos = chunk.getPos();
        int minBlockX = chunkPos.getMinBlockX();
        int minBlockZ = chunkPos.getMinBlockZ();
        boolean checkPreservedWater = !preservedWaterBoxes.isEmpty();
        BlockPos.MutableBlockPos mutablePos = checkPreservedWater ? new BlockPos.MutableBlockPos() : null;
        boolean modified = false;

        for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
            LevelChunkSection section = sections[sectionIndex];
            if (section == null || section.hasOnlyAir() || !section.maybeHas(WorldgenDrainer::isTargetState)) {
                continue;
            }

            int sectionMinY = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(sectionIndex));
            for (int localY = 0; localY < 16; localY++) {
                int worldY = sectionMinY + localY;
                for (int localZ = 0; localZ < 16; localZ++) {
                    int worldZ = minBlockZ + localZ;
                    for (int localX = 0; localX < 16; localX++) {
                        BlockState currentState = section.getBlockState(localX, localY, localZ);
                        if (!isTargetState(currentState)) {
                            continue;
                        }

                        boolean inPreservedWater = false;
                        if (mutablePos != null) {
                            mutablePos.set(minBlockX + localX, worldY, worldZ);
                            inPreservedWater = isInsideAnyBox(preservedWaterBoxes, mutablePos);
                        }

                        BlockState replacement = getReplacement(currentState, worldY, isNether, inPreservedWater);
                        if (replacement == null) {
                            continue;
                        }

                        section.setBlockState(localX, localY, localZ, replacement, false);
                        modified = true;
                    }
                }
            }
        }

        return modified;
    }

    private static void clearDrainedFluidTicks(ChunkAccess chunk) {
        if (!(chunk instanceof ProtoChunk protoChunk)) {
            return;
        }
        if (!(protoChunk.getFluidTicks() instanceof ProtoChunkTicks<?> fluidTicks)) {
            return;
        }

        ProtoChunkTicksAccessor<?> accessor = (ProtoChunkTicksAccessor<?>) fluidTicks;
        List<? extends SavedTick<?>> ticks = accessor.makeitdrain$getTicks();
        if (ticks.isEmpty()) {
            return;
        }

        Set<SavedTick<?>> ticksPerPosition = accessor.makeitdrain$getTicksPerPosition();
        LevelChunkSection[] sections = chunk.getSections();
        ChunkPos chunkPos = chunk.getPos();

        Iterator<? extends SavedTick<?>> iterator = ticks.iterator();
        while (iterator.hasNext()) {
            SavedTick<?> savedTick = iterator.next();
            BlockPos pos = savedTick.pos();
            if (isFluidEmptyInChunk(chunk, sections, chunkPos, pos)) {
                iterator.remove();
                ticksPerPosition.remove(savedTick);
            }
        }
    }

    private static boolean isFluidEmptyInChunk(
        ChunkAccess chunk,
        LevelChunkSection[] sections,
        ChunkPos chunkPos,
        BlockPos pos
    ) {
        if (SectionPos.blockToSectionCoord(pos.getX()) != chunkX(chunkPos)
            || SectionPos.blockToSectionCoord(pos.getZ()) != chunkZ(chunkPos)) {
            return false;
        }
        int sectionIndex = chunk.getSectionIndex(pos.getY());
        if (sectionIndex < 0 || sectionIndex >= sections.length) {
            return true;
        }
        LevelChunkSection section = sections[sectionIndex];
        if (section == null || section.hasOnlyAir()) {
            return true;
        }
        BlockState state = section.getBlockState(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
        return state.getFluidState().isEmpty();
    }

    private static List<BoundingBox> collectPreservedWaterBoxes(
        WorldGenLevel level,
        ChunkAccess chunk,
        StructureManager structureManager
    ) {
        Registry<Structure> structureRegistry = getStructureRegistry(level);
        Set<StructureStart> seenStarts = new HashSet<>();
        List<BoundingBox> preservedWaterBoxes = new ArrayList<>();

        collectLocalStructureStarts(structureRegistry, chunk, seenStarts, preservedWaterBoxes);

        ChunkPos chunkPos = chunk.getPos();
        for (Structure structure : chunk.getAllReferences().keySet()) {
            //? if >=26.3 {
            /*List<StructureStart> starts = structureManager.startsForStructure(chunkX(chunkPos), chunkZ(chunkPos), structure);*/
            //?} else {
            List<StructureStart> starts = structureManager.startsForStructure(chunkPos, candidate -> candidate == structure);
            //?}
            for (StructureStart start : starts) {
                if (isValidStart(start) && seenStarts.add(start)) {
                    classifyStructureStart(structureRegistry, structure, start, preservedWaterBoxes);
                }
            }
        }

        return preservedWaterBoxes.isEmpty() ? List.of() : List.copyOf(preservedWaterBoxes);
    }

    //? if <1.21 {
    /*private static List<BoundingBox> collectPreservedWaterBoxesFromNeighbors(
        ServerLevel level,
        List<ChunkAccess> neighbors,
        ChunkAccess chunk
    ) {
        Registry<Structure> structureRegistry = getStructureRegistry(level);
        Set<StructureStart> seenStarts = new HashSet<>();
        List<BoundingBox> preservedWaterBoxes = new ArrayList<>();

        collectLocalStructureStarts(structureRegistry, chunk, seenStarts, preservedWaterBoxes);

        for (Map.Entry<Structure, LongSet> entry : chunk.getAllReferences().entrySet()) {
            Structure structure = entry.getKey();
            LongIterator iterator = entry.getValue().iterator();
            while (iterator.hasNext()) {
                long packedPos = iterator.nextLong();
                for (ChunkAccess neighbor : neighbors) {
                    if (neighbor == null || packChunkPos(neighbor.getPos()) != packedPos) {
                        continue;
                    }
                    StructureStart start = neighbor.getStartForStructure(structure);
                    if (start != null && start.isValid() && seenStarts.add(start)) {
                        classifyStructureStart(structureRegistry, structure, start, preservedWaterBoxes);
                    }
                    break;
                }
            }
        }

        return preservedWaterBoxes.isEmpty() ? List.of() : List.copyOf(preservedWaterBoxes);
    }*/
    //?} else {
    private static List<BoundingBox> collectPreservedWaterBoxesFromCache(
        ServerLevel level,
        StaticCache2D<GenerationChunkHolder> cache,
        ChunkAccess chunk
    ) {
        Registry<Structure> structureRegistry = getStructureRegistry(level);
        Set<StructureStart> seenStarts = new HashSet<>();
        List<BoundingBox> preservedWaterBoxes = new ArrayList<>();

        collectLocalStructureStarts(structureRegistry, chunk, seenStarts, preservedWaterBoxes);

        for (Map.Entry<Structure, LongSet> entry : chunk.getAllReferences().entrySet()) {
            Structure structure = entry.getKey();
            LongIterator iterator = entry.getValue().iterator();
            while (iterator.hasNext()) {
                long packedPos = iterator.nextLong();
                int refX = ChunkPos.getX(packedPos);
                int refZ = ChunkPos.getZ(packedPos);
                if (!cache.contains(refX, refZ)) {
                    continue;
                }
                GenerationChunkHolder holder = cache.get(refX, refZ);
                if (holder == null) {
                    continue;
                }
                ChunkAccess refChunk = holder.getChunkIfPresentUnchecked(ChunkStatus.STRUCTURE_STARTS);
                if (refChunk == null) {
                    refChunk = holder.getLatestChunk();
                }
                if (refChunk == null) {
                    continue;
                }
                StructureStart start = refChunk.getStartForStructure(structure);
                if (isValidStart(start) && seenStarts.add(start)) {
                    classifyStructureStart(structureRegistry, structure, start, preservedWaterBoxes);
                }
            }
        }

        return preservedWaterBoxes.isEmpty() ? List.of() : List.copyOf(preservedWaterBoxes);
    }
    //?}

    private static boolean isValidStart(StructureStart start) {
        if (start == null) {
            return false;
        }
        //? if >=26.4 {
        /*return !start.getPieces().isEmpty();*/
        //?} else {
        return start.isValid();
        //?}
    }

    private static void collectLocalStructureStarts(
        Registry<Structure> structureRegistry,
        ChunkAccess chunk,
        Set<StructureStart> seenStarts,
        List<BoundingBox> preservedWaterBoxes
    ) {
        for (Map.Entry<Structure, StructureStart> entry : chunk.getAllStarts().entrySet()) {
            StructureStart start = entry.getValue();
            if (isValidStart(start) && seenStarts.add(start)) {
                classifyStructureStart(structureRegistry, entry.getKey(), start, preservedWaterBoxes);
            }
        }
    }

    private static void classifyStructureStart(
        Registry<Structure> structureRegistry,
        Structure structure,
        StructureStart start,
        List<BoundingBox> preservedWaterBoxes
    ) {
        Holder<Structure> holder = structureRegistry.wrapAsHolder(structure);
        if (isExcludedOceanOrNetherStructure(holder)) {
            return;
        }

        //? if >=1.21.11 {
        /*Identifier structureId = structureRegistry.getKey(structure);*/
        //?} else {
        ResourceLocation structureId = structureRegistry.getKey(structure);
        //?}
        if (structureId != null && DrainRules.isDamIdentifier(structureId.getPath())) {
            addStartPieceBoxes(start, preservedWaterBoxes);
            return;
        }

        boolean isVillage = holder.is(StructureTags.VILLAGE);
        for (StructurePiece piece : start.getPieces()) {
            String pieceId = extractPieceIdentifier(piece);
            if (DrainRules.isPreservedWaterPiece(isVillage, pieceId)) {
                preservedWaterBoxes.add(piece.getBoundingBox());
            }
        }
    }

    private static void addStartPieceBoxes(StructureStart start, List<BoundingBox> target) {
        List<StructurePiece> pieces = start.getPieces();
        if (pieces.isEmpty()) {
            target.add(start.getBoundingBox());
            return;
        }
        for (StructurePiece piece : pieces) {
            target.add(piece.getBoundingBox());
        }
    }

    private static boolean isExcludedOceanOrNetherStructure(Holder<Structure> holder) {
        return holder.is(StructureTags.OCEAN_RUIN)
            || holder.is(StructureTags.SHIPWRECK)
            || holder.is(BuiltinStructures.OCEAN_MONUMENT)
            || holder.is(BuiltinStructures.FORTRESS)
            || holder.is(BuiltinStructures.BASTION_REMNANT);
    }

    private static String extractPieceIdentifier(StructurePiece piece) {
        if (piece instanceof PoolElementStructurePiece poolPiece) {
            return poolPiece.getElement().toString().toLowerCase(Locale.ROOT);
        }
        if (piece instanceof TemplateStructurePieceAccessor templatePiece) {
            String templateName = templatePiece.makeitdrain$getTemplateName();
            return templateName != null ? templateName.toLowerCase(Locale.ROOT) : "";
        }
        //? if >=1.21.11 {
        /*Identifier typeKey = BuiltInRegistries.STRUCTURE_PIECE.getKey(piece.getType());*/
        //?} else {
        ResourceLocation typeKey = BuiltInRegistries.STRUCTURE_PIECE.getKey(piece.getType());
        //?}
        return typeKey != null ? typeKey.toString().toLowerCase(Locale.ROOT) : "";
    }

    private static boolean isInsideAnyBox(List<BoundingBox> boxes, BlockPos pos) {
        for (BoundingBox box : boxes) {
            if (box.isInside(pos)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isAlwaysAirBlock(Block block) {
        return block == Blocks.LAVA
            || block == Blocks.SNOW
            || block == Blocks.SNOW_BLOCK
            || block == Blocks.POWDER_SNOW
            || block == Blocks.ICE
            || block == Blocks.PACKED_ICE
            || block == Blocks.BLUE_ICE
            || block == Blocks.FROSTED_ICE;
    }

    private static boolean isRemovableOceanFlora(BlockState state, Block block) {
        return block == Blocks.SEA_PICKLE
            || state.is(BlockTags.CORALS)
            || state.is(BlockTags.CORAL_PLANTS)
            || state.is(BlockTags.WALL_CORALS)
            || state.is(BlockTags.CORAL_BLOCKS);
    }

    private static boolean isTargetState(BlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.WATER || block == Blocks.GRAVEL || isAlwaysAirBlock(block) || isRemovableOceanFlora(state, block)) {
            return true;
        }
        if (state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED)) {
            return true;
        }
        if (state.hasProperty(BlockStateProperties.SNOWY) && state.getValue(BlockStateProperties.SNOWY)) {
            return true;
        }
        FluidState fluidState = state.getFluidState();
        return fluidState.is(FluidTags.WATER) || fluidState.is(FluidTags.LAVA);
    }

    private static BlockState getReplacement(
        BlockState state,
        int worldY,
        boolean isNether,
        boolean inPreservedWater
    ) {
        Block block = state.getBlock();
        if (block == Blocks.WATER) {
            return inPreservedWater ? null : Blocks.AIR.defaultBlockState();
        }
        if (isAlwaysAirBlock(block)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (block == Blocks.GRAVEL) {
            return switch (DrainRules.classifyGravelReplacement(isNether, worldY)) {
                case NETHERRACK -> Blocks.NETHERRACK.defaultBlockState();
                case DEEPSLATE -> Blocks.DEEPSLATE.defaultBlockState();
                case STONE -> Blocks.STONE.defaultBlockState();
            };
        }
        if (isRemovableOceanFlora(state, block)) {
            return inPreservedWater ? null : Blocks.AIR.defaultBlockState();
        }

        boolean updated = false;
        BlockState nextState = state;
        if (!inPreservedWater
            && nextState.hasProperty(BlockStateProperties.WATERLOGGED)
            && nextState.getValue(BlockStateProperties.WATERLOGGED)) {
            nextState = nextState.setValue(BlockStateProperties.WATERLOGGED, false);
            updated = true;
        }
        if (nextState.hasProperty(BlockStateProperties.SNOWY) && nextState.getValue(BlockStateProperties.SNOWY)) {
            nextState = nextState.setValue(BlockStateProperties.SNOWY, false);
            updated = true;
        }
        if (updated) {
            return nextState;
        }

        FluidState fluidState = state.getFluidState();
        if (fluidState.is(FluidTags.WATER)) {
            return inPreservedWater ? null : Blocks.AIR.defaultBlockState();
        }
        if (fluidState.is(FluidTags.LAVA)) {
            return Blocks.AIR.defaultBlockState();
        }
        return null;
    }
}
