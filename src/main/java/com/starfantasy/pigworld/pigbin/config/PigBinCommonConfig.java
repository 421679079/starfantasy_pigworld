package com.starfantasy.pigworld.pigbin.config;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.toml.TomlParser;
import com.starfantasy.pigworld.pigbin.PigBinModule;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.ArrayList;

/** Validated settings for a config reload. */
record PigBinCommonConfig(int startTime, int endTime, long unitsPerCoin, int decreasePercent,
                          int minimumPercent, int maxBins, int initialSlots, GachaRules gacha) {
    record RarityRule(int weight, int pity) { }
    record GachaRules(long singleCost, int targetRequiredHits, List<RarityRule> rarities) {
        GachaRules { rarities = List.copyOf(rarities); }
    }
    static final GachaRules DEFAULT_GACHA = new GachaRules(160, 2, List.of(
            new RarityRule(700, 0), new RarityRule(285, 10), new RarityRule(10, 70), new RarityRule(5, 200)));
    private static final Map<String, Set<String>> KEYS = Map.of(
            "settlement", Set.of("start_time", "end_time"),
            "money", Set.of("units_per_coin"),
            "inflation", Set.of("decrease_percent_per_repeat", "minimum_price_percent"),
            "big_pig_bin", Set.of("max_bins_per_player", "initial_sell_slots"),
            "gacha", Set.of("single_cost", "target_required_hits", "rarities"));

    static PigBinCommonConfig read(Path file) throws IOException {
        final UnmodifiableConfig config;
        try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            try {
                config = new TomlParser().parse(reader);
            } catch (RuntimeException error) {
                throw new IllegalArgumentException("common.toml：TOML 格式错误：" + error.getMessage(), error);
            }
        }
        for (var section : config.entrySet()) {
            var allowed = KEYS.get(section.getKey());
            if (allowed == null) throw invalid(section.getKey(), "未知配置项");
            validateTable(config, section.getKey(), allowed);
        }
        validateTable(config, "gacha.rarities", Set.of("1", "2", "3", "4"));
        var rarities = new ArrayList<RarityRule>();
        long totalWeight = 0;
        for (int rarity = 1; rarity <= 4; rarity++) {
            String key = "gacha.rarities." + rarity;
            validateTable(config, key, Set.of("weight", "pity"));
            var defaults = DEFAULT_GACHA.rarities().get(rarity - 1);
            int weight = (int) integer(config, key + ".weight", defaults.weight(), 0, Integer.MAX_VALUE);
            int pity = (int) integer(config, key + ".pity", defaults.pity(), 0, Integer.MAX_VALUE);
            rarities.add(new RarityRule(weight, pity)); totalWeight += weight;
        }
        if (totalWeight > Integer.MAX_VALUE) throw invalid("gacha.rarities", "权重总和不能超过 " + Integer.MAX_VALUE);
        var gacha = new GachaRules(integer(config, "gacha.single_cost", DEFAULT_GACHA.singleCost(), 1, PigBinModule.MAX_MONEY),
                (int) integer(config, "gacha.target_required_hits", DEFAULT_GACHA.targetRequiredHits(), 1, 999), rarities);
        return new PigBinCommonConfig(
                (int) integer(config, "settlement.start_time", 0, 0, 23999),
                (int) integer(config, "settlement.end_time", 1200, 0, 23999),
                integer(config, "money.units_per_coin", PigBinModule.UNITS_PER_COIN, 1, PigBinModule.MAX_MONEY),
                (int) integer(config, "inflation.decrease_percent_per_repeat", 20, 0, 100),
                (int) integer(config, "inflation.minimum_price_percent", 20, 0, 100),
                (int) integer(config, "big_pig_bin.max_bins_per_player", 1, 1, 5),
                (int) integer(config, "big_pig_bin.initial_sell_slots", 5, 1, 27), gacha);
    }

    private static void validateTable(UnmodifiableConfig config, String key, Set<String> allowed) {
        Object value = config.get(key);
        if (value == null) return;
        if (!(value instanceof UnmodifiableConfig table)) throw invalid(key, "应为配置分组");
        for (var field : table.entrySet()) {
            if (!allowed.contains(field.getKey())) throw invalid(key + "." + field.getKey(), "未知配置项");
        }
    }

    private static long integer(UnmodifiableConfig config, String key, long fallback, long min, long max) {
        Object value = config.get(key);
        if (value == null) return fallback;
        if (!(value instanceof Byte || value instanceof Short || value instanceof Integer || value instanceof Long)) {
            throw invalid(key, "必须为整数");
        }
        long number = ((Number) value).longValue();
        if (number < min || number > max) throw invalid(key, "范围为 " + min + "～" + max);
        return number;
    }

    private static IllegalArgumentException invalid(String key, String message) {
        return new IllegalArgumentException("common.toml → " + key + "：" + message);
    }
}
