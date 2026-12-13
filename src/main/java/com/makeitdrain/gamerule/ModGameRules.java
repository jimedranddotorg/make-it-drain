package com.makeitdrain.gamerule;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;

public final class ModGameRules {
    public static final String RULE_NAME = "worldgenNoFluidsOrSnow";
    public static final String WEATHER_RULE_NAME = "noSnowOrIceWeather";

    private static volatile GameRules.Key<GameRules.BooleanValue> worldgenNoFluidsOrSnow;
    private static volatile GameRules.Key<GameRules.BooleanValue> noSnowOrIceWeather;

    private ModGameRules() {
    }

    public static synchronized void register() {
        if (worldgenNoFluidsOrSnow == null) {
            worldgenNoFluidsOrSnow = GameRules.register(
                RULE_NAME,
                GameRules.Category.MISC,
                GameRules.BooleanValue.create(true)
            );
        }
        if (noSnowOrIceWeather == null) {
            noSnowOrIceWeather = GameRules.register(
                WEATHER_RULE_NAME,
                GameRules.Category.MISC,
                GameRules.BooleanValue.create(true)
            );
        }
    }

    public static GameRules.Key<GameRules.BooleanValue> getKey() {
        return worldgenNoFluidsOrSnow;
    }

    public static GameRules.Key<GameRules.BooleanValue> getWeatherRuleKey() {
        return noSnowOrIceWeather;
    }

    public static boolean isEnabled(LevelAccessor level) {
        return readBooleanRule(level, worldgenNoFluidsOrSnow);
    }

    public static boolean isWeatherSuppressionEnabled(LevelAccessor level) {
        return readBooleanRule(level, noSnowOrIceWeather);
    }

    private static boolean readBooleanRule(LevelAccessor level, GameRules.Key<GameRules.BooleanValue> key) {
        if (level == null) {
            return true;
        }
        if (level instanceof ServerLevel serverLevel) {
            return readRule(serverLevel, key);
        }
        if (level instanceof ServerLevelAccessor serverLevelAccessor) {
            ServerLevel serverLevel = serverLevelAccessor.getLevel();
            if (serverLevel != null) {
                return readRule(serverLevel, key);
            }
        }
        return true;
    }

    private static boolean readRule(ServerLevel serverLevel, GameRules.Key<GameRules.BooleanValue> key) {
        GameRules gameRules = serverLevel.getGameRules();
        if (key == null || gameRules == null) {
            return true;
        }
        return gameRules.getBoolean(key);
    }
}
