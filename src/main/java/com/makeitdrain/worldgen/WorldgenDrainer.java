package com.makeitdrain.worldgen;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

public final class WorldgenDrainer {
    private static final EnumSet<Heightmap.Types> HEIGHTMAPS_TO_REPRIME = EnumSet.of(
        Heightmap.Types.WORLD_SURFACE_WG,
        Heightmap.Types.WORLD_SURFACE,
        Heightmap.Types.OCEAN_FLOOR_WG,
        Heightmap.Types.OCEAN_FLOOR,
        Heightmap.Types.MOTION_BLOCKING,
        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES
    );

    private WorldgenDrainer() {
    }

    public static void drainChunk(WorldGenLevel level, ChunkAccess chunk, StructureManager structureManager) {
        List<BoundingBox> villageBoxes = collectVillageBoundingBoxes(level, chunk, structureManager);

        LevelChunkSection[] sections = chunk.getSections();
        ChunkPos chunkPos = chunk.getPos();
        int minBlockX = chunkPos.getMinBlockX();
        int minBlockZ = chunkPos.getMinBlockZ();
        boolean checkVillages = !villageBoxes.isEmpty();
        BlockPos.MutableBlockPos mutablePos = checkVillages ? new BlockPos.MutableBlockPos() : null;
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
                        BlockState replacement = getReplacement(currentState, worldY);
                        if (replacement == null) {
                            continue;
                        }

                        if (checkVillages) {
                            mutablePos.set(minBlockX + localX, worldY, worldZ);
                            if (isInsideAnyBox(villageBoxes, mutablePos)) {
                                continue;
                            }
                        }

                        section.setBlockState(localX, localY, localZ, replacement, false);
                        modified = true;
                    }
                }
            }
        }

        if (modified) {
            Heightmap.primeHeightmaps(chunk, HEIGHTMAPS_TO_REPRIME);
        }
    }

    private static List<BoundingBox> collectVillageBoundingBoxes(
        WorldGenLevel level,
        ChunkAccess chunk,
        StructureManager structureManager
    ) {
        Registry<Structure> structureRegistry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Set<StructureStart> seenStarts = new HashSet<>();
        List<BoundingBox> boxes = new ArrayList<>();

        for (Map.Entry<Structure, StructureStart> entry : chunk.getAllStarts().entrySet()) {
            StructureStart start = entry.getValue();
            if (start != null && start.isValid() && isVillage(structureRegistry, entry.getKey()) && seenStarts.add(start)) {
                boxes.add(start.getBoundingBox());
            }
        }

        ChunkPos chunkPos = chunk.getPos();
        for (Structure structure : chunk.getAllReferences().keySet()) {
            if (!isVillage(structureRegistry, structure)) {
                continue;
            }
            for (StructureStart start : structureManager.startsForStructure(chunkPos, candidate -> candidate == structure)) {
                if (start != null && start.isValid() && seenStarts.add(start)) {
                    boxes.add(start.getBoundingBox());
                }
            }
        }

        return boxes;
    }

    private static boolean isVillage(Registry<Structure> structureRegistry, Structure structure) {
        return structureRegistry.wrapAsHolder(structure).is(StructureTags.VILLAGE);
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

    private static BlockState getReplacement(BlockState state, int worldY) {
        Block block = state.getBlock();
        if (block == Blocks.WATER
            || block == Blocks.LAVA
            || block == Blocks.SNOW
            || block == Blocks.SNOW_BLOCK
            || block == Blocks.POWDER_SNOW
            || block == Blocks.ICE
            || block == Blocks.PACKED_ICE
            || block == Blocks.BLUE_ICE
            || block == Blocks.FROSTED_ICE) {
            return Blocks.AIR.defaultBlockState();
        }
        if (block == Blocks.GRAVEL) {
            return worldY < 0 ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState();
        }
        return null;
    }
}
