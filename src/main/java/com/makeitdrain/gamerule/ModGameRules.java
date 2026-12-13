package com.makeitdrain.gamerule;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
//? if >=26.4 {
/*import com.makeitdrain.MakeItDrainMod;
import com.mojang.serialization.Codec;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRuleType;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;*/
//?} elif >=1.21.11 {
/*import com.makeitdrain.MakeItDrainMod;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRuleType;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;*/
//?} else {
import net.minecraft.world.level.GameRules;
//?}

public final class ModGameRules {
    //? if >=1.21.11 {
    /*public static final String RULE_NAME = "worldgen_no_fluids_or_snow";
    public static final String WEATHER_RULE_NAME = "no_snow_or_ice_weather";

    private static final DeferredRegister<GameRule<?>> GAME_RULES =
        DeferredRegister.create(Registries.GAME_RULE, MakeItDrainMod.MOD_ID);

    public static final DeferredHolder<GameRule<?>, GameRule<Boolean>> WORLDGEN_NO_FLUIDS_OR_SNOW =
        GAME_RULES.register(RULE_NAME, ModGameRules::createBooleanRule);

    public static final DeferredHolder<GameRule<?>, GameRule<Boolean>> NO_SNOW_OR_ICE_WEATHER =
        GAME_RULES.register(WEATHER_RULE_NAME, ModGameRules::createBooleanRule);

    private ModGameRules() {
    }

    public static void register(IEventBus modEventBus) {
        GAME_RULES.register(modEventBus);
    }

    public static boolean isEnabled(LevelAccessor level) {
        return readBooleanRule(level, WORLDGEN_NO_FLUIDS_OR_SNOW);
    }

    public static boolean isWeatherSuppressionEnabled(LevelAccessor level) {
        return readBooleanRule(level, NO_SNOW_OR_ICE_WEATHER);
    }

    private static boolean readBooleanRule(
        LevelAccessor level,
        DeferredHolder<GameRule<?>, GameRule<Boolean>> holder
    ) {
        if (level == null || !holder.isBound()) {
            return true;
        }
        if (level instanceof ServerLevel serverLevel) {
            return readRule(serverLevel, holder.get());
        }
        if (level instanceof ServerLevelAccessor serverLevelAccessor) {
            ServerLevel serverLevel = serverLevelAccessor.getLevel();
            if (serverLevel != null) {
                return readRule(serverLevel, holder.get());
            }
        }
        return true;
    }

    private static boolean readRule(ServerLevel serverLevel, GameRule<Boolean> rule) {
        GameRules gameRules = serverLevel.getGameRules();
        if (rule == null || gameRules == null) {
            return true;
        }
        try {
            return Boolean.TRUE.equals(gameRules.get(rule));
        } catch (IllegalArgumentException ignored) {
            return true;
        }
    }*/
    //?} else {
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
    //?}

    //? if >=26.4 {
    /*private static GameRule<Boolean> createBooleanRule() {
        return new GameRule<>(
            GameRuleCategory.MISC,
            GameRuleType.BOOL,
            BooleanArgument.INSTANCE,
            GameRuleTypeVisitor::visitBoolean,
            Codec.BOOL,
            value -> value ? 1 : 0,
            true,
            FeatureFlagSet.of()
        );
    }*/
    //?} elif >=1.21.11 {
    /*private static GameRule<Boolean> createBooleanRule() {
        return new GameRule<>(
            GameRuleCategory.MISC,
            GameRuleType.BOOL,
            BoolArgumentType.bool(),
            GameRuleTypeVisitor::visitBoolean,
            Codec.BOOL,
            value -> value ? 1 : 0,
            true,
            FeatureFlagSet.of()
        );
    }*/
    //?}
}
