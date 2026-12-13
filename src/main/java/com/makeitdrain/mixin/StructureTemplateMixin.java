package com.makeitdrain.mixin;

import com.makeitdrain.gamerule.ModGameRules;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(StructureTemplate.class)
public abstract class StructureTemplateMixin {

    @Inject(
        method = "processBlockInfos(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructurePlaceSettings;Ljava/util/List;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;)Ljava/util/List;",
        at = @At("RETURN")
    )
    private static void makeitdrain$replaceStructureTemplateSnow(
        ServerLevelAccessor level,
        BlockPos offset,
        BlockPos pos,
        StructurePlaceSettings settings,
        List<StructureTemplate.StructureBlockInfo> blockInfos,
        StructureTemplate template,
        CallbackInfoReturnable<List<StructureTemplate.StructureBlockInfo>> cir
    ) {
        if (!(level instanceof WorldGenRegion) || !ModGameRules.isEnabled(level)) {
            return;
        }

        List<StructureTemplate.StructureBlockInfo> processed = cir.getReturnValue();
        if (processed == null || processed.isEmpty()) {
            return;
        }

        for (int i = 0; i < processed.size(); i++) {
            StructureTemplate.StructureBlockInfo info = processed.get(i);
            BlockState state = info.state();
            if (state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW)) {
                processed.set(
                    i,
                    new StructureTemplate.StructureBlockInfo(info.pos(), Blocks.STONE_BRICKS.defaultBlockState(), info.nbt())
                );
            } else if (state.is(Blocks.SNOW)) {
                processed.set(
                    i,
                    new StructureTemplate.StructureBlockInfo(info.pos(), Blocks.AIR.defaultBlockState(), info.nbt())
                );
            }
        }
    }
}
