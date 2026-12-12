package com.makeitdrain.gamerule;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;

public final class ModGameRules {
    public static final String RULE_NAME = "worldgenNoFluidsOrSnow";

    public static final GameRules.Key<GameRules.BooleanValue> WORLDGEN_NO_FLUIDS_OR_SNOW =
        GameRules.register(RULE_NAME, GameRules.Category.MISC, GameRules.BooleanValue.create(true));

    private ModGameRules() {
    }

    public static void init() {
        // Triggers static initialization to register the GameRule before world creation.
    }

    public static boolean isEnabled(LevelAccessor level) {
        if (level == null) {
            return true;
        }
        if (level instanceof ServerLevel serverLevel) {
            return readRule(serverLevel);
        }
        if (level instanceof ServerLevelAccessor serverLevelAccessor) {
            ServerLevel serverLevel = serverLevelAccessor.getLevel();
            if (serverLevel != null) {
                return readRule(serverLevel);
            }
        }
        return true;
    }

    private static boolean readRule(ServerLevel serverLevel) {
        GameRules gameRules = serverLevel.getGameRules();
        if (gameRules == null) {
            return true;
        }
        return gameRules.getBoolean(WORLDGEN_NO_FLUIDS_OR_SNOW);
    }
}
