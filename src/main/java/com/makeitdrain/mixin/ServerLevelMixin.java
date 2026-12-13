package com.makeitdrain.mixin;

import com.makeitdrain.gamerule.ModGameRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {

    @Inject(
        method = "tickPrecipitation(Lnet/minecraft/core/BlockPos;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void makeitdrain$cancelPrecipitationEffects(BlockPos pos, CallbackInfo ci) {
        if (ModGameRules.isWeatherSuppressionEnabled((ServerLevel) (Object) this)) {
            ci.cancel();
        }
    }
}
