package com.starfantasy.pigworld.pigbin.client;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

final class PigBinClientConfig {
    private static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.BooleanValue GLOBAL_SEARCH;
    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        GLOBAL_SEARCH = builder.comment("Search all shop categories by default. Updated when the shop closes.")
                .define("globalShopSearch", true);
        SPEC = builder.build();
    }

    private PigBinClientConfig() { }

    static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, SPEC, "starfantasy_pigworld/pig_bin/client.toml");
    }

    static boolean globalSearch() { return GLOBAL_SEARCH.get(); }

    static void saveSearchScope(boolean global) {
        if (GLOBAL_SEARCH.get() != global) {
            // Forge 1.20.1 saves synchronously when the config value changes.
            GLOBAL_SEARCH.set(global);
        }
    }
}
