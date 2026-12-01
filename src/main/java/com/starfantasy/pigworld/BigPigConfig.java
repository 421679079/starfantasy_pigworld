package com.starfantasy.pigworld;

import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

public final class BigPigConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> NAMES;
    public static final ForgeConfigSpec.IntValue FOODS, ENTRY_HEIGHT;
    public static final ForgeConfigSpec.BooleanValue REPEAT;
    public static final ForgeConfigSpec.DoubleValue SPECIAL_PIG_HEALTH;
    static {
        var b = new ForgeConfigSpec.Builder();
        NAMES = b.comment("可触发玩法的猪的名字。").defineListAllowEmpty("names", List.of("群猪", "Big Big Pig", "大猪猪"), v -> v instanceof String s && !s.isBlank());
        FOODS = b.comment("每轮需要的不同食物种类。").defineInRange("required_foods", 20, 1, 100000);
        REPEAT = b.comment("是否允许重复完成。").define("repeatable", true);
        ENTRY_HEIGHT = b.comment("在主世界骑乘飞猪超过此高度时进入猪咪世界。").defineInRange("entry_height", 500, -64, 1000000);
        SPECIAL_PIG_HEALTH = b.comment("特殊猪首次变形后的血量。").defineInRange("special_pig_health", 100.0, 1.0, 1000000.0);
        SPEC = b.build();
    }
    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, SPEC, "starfantasy_pigworld/big_pig.toml");
    }
    private BigPigConfig() { }
}
