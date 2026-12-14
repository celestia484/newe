package com.returnbydeath;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(ReturnByDeath.MOD_ID)
public class ReturnByDeath {
    public static final String MOD_ID = "returnbydeath";

    public ReturnByDeath(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
    }
}
