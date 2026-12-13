package com.makeitdrain;

import com.makeitdrain.entity.GuardianSuppressionHandler;
import com.makeitdrain.gamerule.ModGameRules;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
//? if <1.21.11 {
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
//?}
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(MakeItDrainMod.MOD_ID)
public final class MakeItDrainMod {
    public static final String MOD_ID = "makeitdrain";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MakeItDrainMod(IEventBus modEventBus) {
        //? if >=1.21.11 {
        /*ModGameRules.register(modEventBus);*/
        //?} else {
        modEventBus.addListener(this::onCommonSetup);
        //?}
        NeoForge.EVENT_BUS.register(GuardianSuppressionHandler.class);
        LOGGER.info(
            "Make It Drain initialized (GameRules '{}' and '{}').",
            ModGameRules.RULE_NAME,
            ModGameRules.WEATHER_RULE_NAME
        );
    }

    //? if <1.21.11 {
    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModGameRules::register);
    }
    //?}
}
