package com.starfantasy.pigworld.enchantment;

import com.starfantasy.pigworld.PigWorldMod;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.common.ForgeConfigSpec;

public final class EnchantmentConfig {
    public static final String FILE_NAME = PigWorldMod.ID + "/enchantment.toml";
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.ConfigValue<String> UNBREAKABLE_RARITY;
    public static final ForgeConfigSpec.BooleanValue UNBREAKABLE_ALLOW_TABLE;
    public static final ForgeConfigSpec.BooleanValue UNBREAKABLE_ALLOW_LOOT;
    public static final ForgeConfigSpec.BooleanValue UNBREAKABLE_ALLOW_TRADING;
    private static volatile Values serverValues;

    public record Values(Enchantment.Rarity rarity, boolean allowTable, boolean allowLoot, boolean allowTrading) {}

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("无法破坏 / starfantasy_pigworld:unbreakable").push("unbreakable");
        UNBREAKABLE_RARITY = builder
                .comment("附魔稀有度：COMMON(10)、UNCOMMON(5)、RARE(2)、VERY_RARE(1)",
                        "允许值: COMMON, UNCOMMON, RARE, VERY_RARE")
                .define("rarity", Enchantment.Rarity.VERY_RARE.name(), value -> value instanceof String name
                        && Arrays.stream(Enchantment.Rarity.values()).anyMatch(rarity -> rarity.name().equalsIgnoreCase(name)));
        UNBREAKABLE_ALLOW_TABLE = builder.comment("是否允许附魔台出现").define("allow_enchanting_table", false);
        UNBREAKABLE_ALLOW_LOOT = builder
                .comment("是否允许宝箱战利品生成")
                .define("allow_in_loot", false);
        UNBREAKABLE_ALLOW_TRADING = builder
                .comment("是否允许图书管理员出售")
                .define("allow_villager_trading", false);
        builder.pop();
        SPEC = builder.build();
    }

    private EnchantmentConfig() {}

    public static Enchantment.Rarity unbreakableRarity() {
        Values values = serverValues;
        return values == null ? localRarity() : values.rarity();
    }

    public static boolean allowUnbreakableTable() {
        Values values = serverValues;
        return values == null ? read(UNBREAKABLE_ALLOW_TABLE) : values.allowTable();
    }

    public static boolean allowUnbreakableLoot() {
        Values values = serverValues;
        return values == null ? read(UNBREAKABLE_ALLOW_LOOT) : values.allowLoot();
    }

    public static boolean allowUnbreakableTrading() {
        Values values = serverValues;
        return values == null ? read(UNBREAKABLE_ALLOW_TRADING) : values.allowTrading();
    }

    private static Enchantment.Rarity localRarity() {
        return Enchantment.Rarity.valueOf(read(UNBREAKABLE_RARITY).toUpperCase(Locale.ROOT));
    }

    public static Values localValues() {
        return new Values(localRarity(), read(UNBREAKABLE_ALLOW_TABLE),
                read(UNBREAKABLE_ALLOW_LOOT), read(UNBREAKABLE_ALLOW_TRADING));
    }

    /** Client session overrides never overwrite the local config file. */
    public static void acceptServerValues(Values values) { serverValues = values; }

    public static void clearServerValues() { serverValues = null; }

    private static <T> T read(ForgeConfigSpec.ConfigValue<T> value) {
        // Registry/creative queries can happen before common configs finish loading.
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }
}
