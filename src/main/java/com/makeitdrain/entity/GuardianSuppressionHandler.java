package com.makeitdrain.entity;

import com.makeitdrain.gamerule.ModGameRules;
import com.makeitdrain.worldgen.DrainRules;
import com.makeitdrain.worldgen.WorldgenDrainer;
import net.minecraft.world.entity.EntityType;
//? if >=26.2 {
/*import net.minecraft.world.entity.EntityTypes;*/
//?}
import net.minecraft.world.entity.monster.Guardian;
import net.neoforged.bus.api.SubscribeEvent;
//? if <1.20.6 {
/*import net.neoforged.bus.api.Event;*/
//?}
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
//? if >=1.20.6 {
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
//?}
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

public final class GuardianSuppressionHandler {
    private GuardianSuppressionHandler() {
    }

    @SubscribeEvent
    public static void onSpawnPlacementCheck(MobSpawnEvent.SpawnPlacementCheck event) {
        EntityType<?> entityType = event.getEntityType();
        //? if >=26.2 {
        /*boolean isGuardian = entityType == EntityTypes.GUARDIAN || entityType == EntityTypes.ELDER_GUARDIAN;*/
        //?} else {
        boolean isGuardian = entityType == EntityType.GUARDIAN || entityType == EntityType.ELDER_GUARDIAN;
        //?}
        if (isGuardian
            && DrainRules.isSuppressedSpawnType(event.getSpawnType())
            && ModGameRules.isEnabled(event.getLevel())) {
            //? if <1.20.6 {
            /*event.setResult(Event.Result.DENY);*/
            //?} else {
            event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
            //?}
        }
    }

    @SubscribeEvent
    //? if <1.20.6 {
    /*public static void onFinalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {*/
    //?} else {
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
    //?}
        if (event.getEntity() instanceof Guardian
            && DrainRules.isSuppressedSpawnType(event.getSpawnType())
            && ModGameRules.isEnabled(event.getLevel())) {
            event.setSpawnCancelled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide()
            && event.getEntity() instanceof Guardian guardian
            && DrainRules.isSuppressedSpawnType(guardian.getSpawnType())
            && ModGameRules.isEnabled(event.getLevel())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        WorldgenDrainer.clearCache();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        WorldgenDrainer.clearCache();
    }
}
