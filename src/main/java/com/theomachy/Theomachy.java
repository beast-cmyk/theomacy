package com.theomachy;

import com.mojang.logging.LogUtils;
import com.theomachy.net.Net;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/** Theomachy, the war of the gods: be any of the gods of Olympus, with your own skin under their robes. */
@Mod(Theomachy.ID)
public class Theomachy {
    public static final String ID = "theomachy";
    public static final Logger LOG = LogUtils.getLogger();

    public Theomachy() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        Reg.init(bus);
        Net.init();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Conf.SPEC);
    }
}
