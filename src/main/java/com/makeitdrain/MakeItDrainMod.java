package com.makeitdrain;

import com.makeitdrain.gamerule.ModGameRules;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;

@Mod(MakeItDrainMod.MOD_ID)
public final class MakeItDrainMod {
    public static final String MOD_ID = "makeitdrain";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MakeItDrainMod(IEventBus modEventBus) {
        modEventBus.addListener(this::onCommonSetup);
        LOGGER.info(
            "Make It Drain initialized (GameRules '{}' and '{}').",
            ModGameRules.RULE_NAME,
            ModGameRules.WEATHER_RULE_NAME
        );
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModGameRules::register);
    }
}
