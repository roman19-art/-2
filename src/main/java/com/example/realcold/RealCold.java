package com.example.realcold;

import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(RealCold.MODID)
public class RealCold {
    public static final String MODID = "realcold";

    // Конструктор без параметров работает на всех 47.x (на свежих возможно предупреждение deprecation).
    public RealCold() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(ColdCapability::register);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ColdConfig.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ColdConfig.CLIENT_SPEC);
        ColdNetwork.register();
    }
}
