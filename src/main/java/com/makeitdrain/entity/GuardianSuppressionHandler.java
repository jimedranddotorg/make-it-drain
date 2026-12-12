package com.makeitdrain.entity;

import com.makeitdrain.MakeItDrainMod;
import com.makeitdrain.gamerule.ModGameRules;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Guardian;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

@EventBusSubscriber(modid = MakeItDrainMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public final class GuardianSuppressionHandler {
    private GuardianSuppressionHandler() {
    }

    @SubscribeEvent
    public static void onSpawnPlacementCheck(MobSpawnEvent.SpawnPlacementCheck event) {
        EntityType<?> entityType = event.getEntityType();
        if ((entityType == EntityType.GUARDIAN || entityType == EntityType.ELDER_GUARDIAN)
            && ModGameRules.isEnabled(event.getLevel())) {
            event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
        }
    }

    @SubscribeEvent
    public static void onPositionCheck(MobSpawnEvent.PositionCheck event) {
        if (event.getEntity() instanceof Guardian && ModGameRules.isEnabled(event.getLevel())) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
        }
    }

    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (event.getEntity() instanceof Guardian && ModGameRules.isEnabled(event.getLevel())) {
            event.setSpawnCancelled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide()
            && event.getEntity() instanceof Guardian
            && ModGameRules.isEnabled(event.getLevel())) {
            event.setCanceled(true);
        }
    }
}
