package com.makeitdrain;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(MakeItDrainMod.MOD_ID)
public final class MakeItDrainMod {
    public static final String MOD_ID = "makeitdrain";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MakeItDrainMod() {
        LOGGER.info("Make It Drain initialized (worldgen-only mode).");
    }
}
