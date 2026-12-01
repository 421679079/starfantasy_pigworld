package com.starfantasy.pigworld.config;

import com.starfantasy.pigworld.PigWorldMod;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

public final class ItemConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue HARVEST_CHANCE;
    public static final ForgeConfigSpec.IntValue MIN_EXTRA, MAX_EXTRA;
    public static final ForgeConfigSpec.IntValue TILLING_RING_MIN_XP, TILLING_RING_MAX_XP;
    public static final ForgeConfigSpec.IntValue FLUID_REPULSION_RADIUS;

    static {
        var builder = new ForgeConfigSpec.Builder();
        builder.comment("丰收手套和丰收号角共用的额外收获效果。").push("harvest_gloves");
        HARVEST_CHANCE = builder.comment("每次收获成熟作物时触发额外产出的概率，0.2 表示 20%。")
                .defineInRange("chance", 0.2, 0.0, 1.0);
        MIN_EXTRA = builder.comment("触发时额外收取的最少数量。超过基础上限时按基础上限计算。")
                .defineInRange("min_extra", 1, 1, 64);
        MAX_EXTRA = builder.comment("触发时额外收取的基础上限。每满 3 点幸运再提高 1 个，最多提高 3 个。")
                .defineInRange("max_extra", 2, 1, 64);
        builder.pop();
        builder.comment("耕耘指环的经验范围。").push("farming");
        TILLING_RING_MIN_XP = builder.defineInRange("tilling_ring_min_xp", 1, 1, 10000);
        TILLING_RING_MAX_XP = builder.defineInRange("tilling_ring_max_xp", 10, 1, 10000);
        builder.pop();
        builder.comment("胸针的排液半径。").push("fluid_repulsion");
        FLUID_REPULSION_RADIUS = builder.defineInRange("radius", 5, 1, 6);
        builder.pop();
        SPEC = builder.build();
    }

    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, SPEC, PigWorldMod.ID + "/item.toml");
    }

    private ItemConfig() {}
}
