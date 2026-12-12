package com.makeitdrain.worldgen;

import com.makeitdrain.gamerule.ModGameRules;
import com.makeitdrain.mixin.TemplateStructurePieceAccessor;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.StaticCache2D;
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
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.material.FluidState;

public final class WorldgenDrainer {
    private static final EnumSet<Heightmap.Types> HEIGHTMAPS_TO_REPRIME = EnumSet.of(
        Heightmap.Types.WORLD_SURFACE_WG,
        Heightmap.Types.WORLD_SURFACE,
        Heightmap.Types.OCEAN_FLOOR_WG,
        Heightmap.Types.OCEAN_FLOOR,
        Heightmap.Types.MOTION_BLOCKING,
        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES
    );

    private static final Pattern DAM_IDENTIFIER_PATTERN = Pattern.compile("(?:^|[^a-z0-9])dams?(?:[^a-z0-9]|$)");

    private record ChunkKey(ResourceKey<Level> dimension, long chunkPos) {
    }

    private record StructureMasks(List<BoundingBox> snowToStoneBrickBoxes, List<BoundingBox> preservedWaterBoxes) {
        private static final StructureMasks EMPTY = new StructureMasks(List.of(), List.of());

        private boolean isEmpty() {
            return snowToStoneBrickBoxes.isEmpty() && preservedWaterBoxes.isEmpty();
        }
    }

    private static final ConcurrentHashMap<ChunkKey, StructureMasks> STRUCTURE_MASK_CACHE = new ConcurrentHashMap<>();

    private WorldgenDrainer() {
    }

    public static void drainAfterFeatures(WorldGenLevel level, ChunkAccess chunk, StructureManager structureManager) {
        if (!ModGameRules.isEnabled(level)) {
            return;
        }

        StructureMasks masks = collectStructureMasks(level, chunk, structureManager);
        if (!masks.isEmpty()) {
            STRUCTURE_MASK_CACHE.put(
                new ChunkKey(level.getLevel().dimension(), chunk.getPos().toLong()),
                masks
            );
        }

        if (drainChunkSections(chunk, masks)) {
            Heightmap.primeHeightmaps(chunk, HEIGHTMAPS_TO_REPRIME);
        }
    }

    public static void drainBeforeInitializeLight(
        ServerLevel level,
        StaticCache2D<GenerationChunkHolder> cache,
        ChunkAccess chunk
    ) {
        ChunkKey key = new ChunkKey(level.dimension(), chunk.getPos().toLong());
        StructureMasks cachedMasks = STRUCTURE_MASK_CACHE.remove(key);
        if (!ModGameRules.isEnabled(level)) {
            return;
        }
        if (chunk instanceof ImposterProtoChunk || chunk.getPersistedStatus().isOrAfter(ChunkStatus.INITIALIZE_LIGHT)) {
            return;
        }

        StructureMasks masks = cachedMasks != null
            ? cachedMasks
            : collectStructureMasksFromCache(level, cache, chunk);

        if (drainChunkSections(chunk, masks)) {
            Heightmap.primeHeightmaps(chunk, HEIGHTMAPS_TO_REPRIME);
        }
    }

    private static boolean drainChunkSections(ChunkAccess chunk, StructureMasks masks) {
        LevelChunkSection[] sections = chunk.getSections();
        ChunkPos chunkPos = chunk.getPos();
        int minBlockX = chunkPos.getMinBlockX();
        int minBlockZ = chunkPos.getMinBlockZ();
        boolean checkSnowStructures = !masks.snowToStoneBrickBoxes().isEmpty();
        boolean checkPreservedWater = !masks.preservedWaterBoxes().isEmpty();
        BlockPos.MutableBlockPos mutablePos = (checkSnowStructures || checkPreservedWater)
            ? new BlockPos.MutableBlockPos()
            : null;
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

                        boolean inSnowStructure = false;
                        boolean inPreservedWater = false;
                        if (mutablePos != null) {
                            mutablePos.set(minBlockX + localX, worldY, worldZ);
                            if (checkSnowStructures) {
                                inSnowStructure = isInsideAnyBox(masks.snowToStoneBrickBoxes(), mutablePos);
                            }
                            if (checkPreservedWater) {
                                inPreservedWater = isInsideAnyBox(masks.preservedWaterBoxes(), mutablePos);
                            }
                        }

                        BlockState replacement = getReplacement(currentState, worldY, inSnowStructure, inPreservedWater);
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

    private static StructureMasks collectStructureMasks(
        WorldGenLevel level,
        ChunkAccess chunk,
        StructureManager structureManager
    ) {
        Registry<Structure> structureRegistry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Set<StructureStart> seenStarts = new HashSet<>();
        List<BoundingBox> snowBoxes = new ArrayList<>();
        List<BoundingBox> preservedWaterBoxes = new ArrayList<>();

        for (Map.Entry<Structure, StructureStart> entry : chunk.getAllStarts().entrySet()) {
            StructureStart start = entry.getValue();
            if (start != null && start.isValid() && seenStarts.add(start)) {
                classifyStructureStart(structureRegistry, entry.getKey(), start, snowBoxes, preservedWaterBoxes);
            }
        }

        ChunkPos chunkPos = chunk.getPos();
        for (Structure structure : chunk.getAllReferences().keySet()) {
            for (StructureStart start : structureManager.startsForStructure(chunkPos, candidate -> candidate == structure)) {
                if (start != null && start.isValid() && seenStarts.add(start)) {
                    classifyStructureStart(structureRegistry, structure, start, snowBoxes, preservedWaterBoxes);
                }
            }
        }

        if (snowBoxes.isEmpty() && preservedWaterBoxes.isEmpty()) {
            return StructureMasks.EMPTY;
        }
        return new StructureMasks(snowBoxes, preservedWaterBoxes);
    }

    private static StructureMasks collectStructureMasksFromCache(
        ServerLevel level,
        StaticCache2D<GenerationChunkHolder> cache,
        ChunkAccess chunk
    ) {
        Registry<Structure> structureRegistry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Set<StructureStart> seenStarts = new HashSet<>();
        List<BoundingBox> snowBoxes = new ArrayList<>();
        List<BoundingBox> preservedWaterBoxes = new ArrayList<>();

        for (Map.Entry<Structure, StructureStart> entry : chunk.getAllStarts().entrySet()) {
            StructureStart start = entry.getValue();
            if (start != null && start.isValid() && seenStarts.add(start)) {
                classifyStructureStart(structureRegistry, entry.getKey(), start, snowBoxes, preservedWaterBoxes);
            }
        }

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
                if (start != null && start.isValid() && seenStarts.add(start)) {
                    classifyStructureStart(structureRegistry, structure, start, snowBoxes, preservedWaterBoxes);
                }
            }
        }

        if (snowBoxes.isEmpty() && preservedWaterBoxes.isEmpty()) {
            return StructureMasks.EMPTY;
        }
        return new StructureMasks(snowBoxes, preservedWaterBoxes);
    }

    private static void classifyStructureStart(
        Registry<Structure> structureRegistry,
        Structure structure,
        StructureStart start,
        List<BoundingBox> snowToStoneBrickBoxes,
        List<BoundingBox> preservedWaterBoxes
    ) {
        Holder<Structure> holder = structureRegistry.wrapAsHolder(structure);
        ResourceLocation structureId = structureRegistry.getKey(structure);
        boolean excluded = isExcludedOceanOrNetherStructure(holder);

        if (isSnowToStoneBrickStructure(holder, structureId, excluded)) {
            addStartPieceBoxes(start, snowToStoneBrickBoxes);
        }

        if (excluded) {
            return;
        }

        if (structureId != null && isDamIdentifier(structureId.getPath().toLowerCase(Locale.ROOT))) {
            addStartPieceBoxes(start, preservedWaterBoxes);
            return;
        }

        boolean isVillage = holder.is(StructureTags.VILLAGE);
        for (StructurePiece piece : start.getPieces()) {
            String pieceId = extractPieceIdentifier(piece);
            if (pieceId.isEmpty()) {
                continue;
            }
            if (isDamIdentifier(pieceId) || (isVillage && isFarmOrFisherIdentifier(pieceId))) {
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
            || holder.is(BuiltinStructures.BASTION_REMNANT)
            || holder.is(BuiltinStructures.DESERT_PYRAMID);
    }

    private static boolean isSnowToStoneBrickStructure(
        Holder<Structure> holder,
        ResourceLocation structureId,
        boolean excluded
    ) {
        if (holder.is(StructureTags.VILLAGE)
            || holder.is(BuiltinStructures.IGLOO)
            || holder.is(BuiltinStructures.PILLAGER_OUTPOST)
            || holder.is(BuiltinStructures.TRAIL_RUINS)) {
            return true;
        }
        if (excluded || structureId == null) {
            return false;
        }
        String path = structureId.getPath().toLowerCase(Locale.ROOT);
        return path.contains("igloo")
            || path.contains("snow")
            || path.contains("frozen")
            || path.contains("frost")
            || path.contains("tundra")
            || path.contains("glacier");
    }

    private static boolean isDamIdentifier(String identifier) {
        return !identifier.isEmpty() && DAM_IDENTIFIER_PATTERN.matcher(identifier).find();
    }

    private static boolean isFarmOrFisherIdentifier(String identifier) {
        return identifier.contains("farm") || identifier.contains("fisher");
    }

    private static String extractPieceIdentifier(StructurePiece piece) {
        if (piece instanceof PoolElementStructurePiece poolPiece) {
            return poolPiece.getElement().toString().toLowerCase(Locale.ROOT);
        }
        if (piece instanceof TemplateStructurePieceAccessor templatePiece) {
            String templateName = templatePiece.makeitdrain$getTemplateName();
            return templateName != null ? templateName.toLowerCase(Locale.ROOT) : "";
        }
        ResourceLocation typeKey = BuiltInRegistries.STRUCTURE_PIECE.getKey(piece.getType());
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

    private static boolean isTargetState(BlockState state) {
        if (state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED)) {
            return true;
        }
        if (state.hasProperty(BlockStateProperties.SNOWY) && state.getValue(BlockStateProperties.SNOWY)) {
            return true;
        }
        FluidState fluidState = state.getFluidState();
        if (fluidState.is(FluidTags.WATER) || fluidState.is(FluidTags.LAVA)) {
            return true;
        }
        Block block = state.getBlock();
        return block == Blocks.WATER
            || block == Blocks.LAVA
            || block == Blocks.SNOW
            || block == Blocks.SNOW_BLOCK
            || block == Blocks.POWDER_SNOW
            || block == Blocks.ICE
            || block == Blocks.PACKED_ICE
            || block == Blocks.BLUE_ICE
            || block == Blocks.FROSTED_ICE
            || block == Blocks.GRAVEL;
    }

    private static BlockState getReplacement(
        BlockState state,
        int worldY,
        boolean inSnowStructure,
        boolean inPreservedWater
    ) {
        Block block = state.getBlock();
        if (block == Blocks.WATER) {
            return inPreservedWater ? null : Blocks.AIR.defaultBlockState();
        }
        if (block == Blocks.LAVA
            || block == Blocks.ICE
            || block == Blocks.PACKED_ICE
            || block == Blocks.BLUE_ICE
            || block == Blocks.FROSTED_ICE) {
            return Blocks.AIR.defaultBlockState();
        }
        if (block == Blocks.SNOW || block == Blocks.SNOW_BLOCK || block == Blocks.POWDER_SNOW) {
            return inSnowStructure ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.AIR.defaultBlockState();
        }
        if (block == Blocks.GRAVEL) {
            return worldY < 0 ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState();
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
