package com.makeitdrain.mixin;

import java.util.List;
import java.util.Set;
import net.minecraft.world.ticks.ProtoChunkTicks;
import net.minecraft.world.ticks.SavedTick;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ProtoChunkTicks.class)
public interface ProtoChunkTicksAccessor<T> {
    @Accessor("ticks")
    List<SavedTick<T>> makeitdrain$getTicks();

    @Accessor("ticksPerPosition")
    Set<SavedTick<?>> makeitdrain$getTicksPerPosition();
}
