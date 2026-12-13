package com.makeitdrain.mixin;

import com.makeitdrain.gamerule.ModGameRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(StructurePiece.class)
public abstract class StructurePieceMixin {

    @Redirect(
        method = "placeBlock(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/block/state/BlockState;IIILnet/minecraft/world/level/levelgen/structure/BoundingBox;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/WorldGenLevel;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"
        )
    )
    private boolean makeitdrain$replaceStructurePieceSnow(
        WorldGenLevel instance,
        BlockPos pos,
        BlockState state,
        int flags
    ) {
        BlockState mappedState = state;
        if (instance instanceof WorldGenRegion && ModGameRules.isEnabled(instance)) {
            if (state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW)) {
                mappedState = Blocks.STONE_BRICKS.defaultBlockState();
            } else if (state.is(Blocks.SNOW)) {
                mappedState = Blocks.AIR.defaultBlockState();
            }
        }
        return instance.setBlock(pos, mappedState, flags);
    }
}
