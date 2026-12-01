package com.starfantasy.pigworld.pigbin.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.starfantasy.pigworld.pigbin.PigBinModule;
import com.starfantasy.pigworld.pigbin.gacha.GachaReward;
import com.starfantasy.pigworld.pigbin.shop.ShopEntry;
import com.starfantasy.pigworld.pigbin.shop.ShopLabel;
import com.starfantasy.pigworld.pigbin.shop.ShopTab;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.loading.FMLPaths;

public final class PigBinConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_DIR = FMLPaths.CONFIGDIR.get().resolve(PigBinModule.MOD_ID).resolve("pig_bin");
    private static final Path COMMON_FILE = CONFIG_DIR.resolve("common.toml");
    private static final Path SELL_PRICES_FILE = CONFIG_DIR.resolve("sell_prices.json");
    private static final Path SHOP_FILE = CONFIG_DIR.resolve("shop.json");
    private static final Path GACHA_FILE = CONFIG_DIR.resolve("gacha.json");
    private static final int MAX_SHOP_TABS = 7;

    private static int settlementStartTime = 0;
    private static int settlementEndTime = 1200;
    private static int maxBinsPerPlayer = 1;
    private static int initialSellSlots = 5;
    private static int inflationDecreasePercentPerRepeat = 20;
    private static int inflationMinimumPricePercent = 20;
    private static long unitsPerCoin = PigBinModule.UNITS_PER_COIN;
    private static long gachaSingleCost = 160L;
    private static int gachaTargetRequiredHits = 2;
    private static final Map<ResourceLocation, Long> sellPriceUnits = new LinkedHashMap<>();
    private static final List<ShopTab> shopTabs = new ArrayList<>();
    private static final int[] gachaWeights = new int[5];
    private static final int[] gachaPity = new int[5];
    private static final Map<Integer, List<GachaReward>> gachaRewards = new LinkedHashMap<>();

    private PigBinConfig() {
    }

    public static void load() {
        try {
            Files.createDirectories(CONFIG_DIR);
            writeDefaultFiles();
            reloadEconomy();
        } catch (IOException error) {
            throw new IllegalStateException("Cannot load starfantasy_pigworld config", error);
        }
    }

    public static void reloadEconomy() {
        try {
            PigBinCommonConfig common = PigBinCommonConfig.read(COMMON_FILE);
            Map<ResourceLocation, Long> reloadedSellPrices = parseSellPrices(readObject(SELL_PRICES_FILE));
            List<ShopTab> reloadedShopTabs = parseShop(readObject(SHOP_FILE));
            Map<Integer, List<GachaReward>> reloadedGacha = parseGacha(readObject(GACHA_FILE));
            applyCommon(common);
            sellPriceUnits.clear();
            sellPriceUnits.putAll(reloadedSellPrices);
            shopTabs.clear();
            shopTabs.addAll(reloadedShopTabs);
            applyGacha(reloadedGacha);
        } catch (IOException error) {
            throw new IllegalStateException("Cannot reload starfantasy_pigworld economy config", error);
        }
    }

    public static int settlementStartTime() {
        return settlementStartTime;
    }

    public static int settlementEndTime() {
        return settlementEndTime;
    }

    public static int maxBinsPerPlayer() {
        return maxBinsPerPlayer;
    }

    public static int initialSellSlots() {
        return initialSellSlots;
    }

    public static long unitsPerCoin() {
        return unitsPerCoin;
    }

    public static int inflationDecreasePercentPerRepeat() {
        return inflationDecreasePercentPerRepeat;
    }

    public static int inflationMinimumPricePercent() {
        return inflationMinimumPricePercent;
    }

    public static boolean inflationActive() {
        return inflationDecreasePercentPerRepeat > 0 && inflationMinimumPricePercent < 100;
    }

    public static long gachaSingleCost() {
        return gachaSingleCost;
    }

    public static int gachaTargetRequiredHits() {
        return gachaTargetRequiredHits;
    }

    public static int gachaWeight(int rarity) {
        return rarity >= 1 && rarity <= 4 ? gachaWeights[rarity] : 0;
    }

    public static int gachaPity(int rarity) {
        return rarity >= 1 && rarity <= 4 ? gachaPity[rarity] : 0;
    }

    public static List<GachaReward> gachaRewards(int rarity) {
        return Collections.unmodifiableList(gachaRewards.getOrDefault(rarity, List.of()));
    }

    public static Map<ResourceLocation, Long> sellPrices() {
        return Collections.unmodifiableMap(sellPriceUnits);
    }

    public static int sellPriceCount() {
        return sellPriceUnits.size();
    }

    public static int shopEntryCount() {
        int count = 0;
        for (ShopTab tab : shopTabs) {
            count += tab.entries().size();
        }
        return count;
    }

    public static long getSellPriceUnits(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0L;
        }
        ResourceLocation id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) {
            return 0L;
        }
        return sellPriceUnits.getOrDefault(id, 0L);
    }

    public static List<ShopTab> shopTabs() {
        return Collections.unmodifiableList(shopTabs);
    }

    public static ShopEntry findShopEntry(String tabId, int entryIndex) {
        for (ShopTab tab : shopTabs) {
            if (!tab.id().equals(tabId)) {
                continue;
            }
            if (entryIndex >= 0 && entryIndex < tab.entries().size()) {
                return tab.entries().get(entryIndex);
            }
        }
        return null;
    }

    public static String formatUnits(long units) {
        long whole = units / unitsPerCoin;
        long fraction = Math.floorMod(units, unitsPerCoin);
        if (fraction == 0L) {
            return Long.toString(whole);
        }
        int digits = Long.toString(unitsPerCoin - 1L).length();
        String text = String.format(java.util.Locale.ROOT, "%d.%0" + digits + "d", whole, fraction);
        while (text.endsWith("0")) {
            text = text.substring(0, text.length() - 1);
        }
        return text;
    }

    public static String formatMoney(long money) {
        long clamped = Math.max(0L, Math.min(PigBinModule.MAX_MONEY, money));
        if (clamped >= 10_000_000L) {
            return compactMoney(clamped, 1_000_000L, "M");
        }
        if (clamped >= 10_000L) {
            return compactMoney(clamped, 1_000L, "k");
        }
        return Long.toString(clamped);
    }

    private static String compactMoney(long value, long unit, String suffix) {
        long tenths = value / (unit / 10L);
        if (tenths % 10L == 0L) {
            return (tenths / 10L) + suffix;
        }
        return String.format(java.util.Locale.ROOT, "%d.%d%s", tenths / 10L, tenths % 10L, suffix);
    }

    private static void writeDefaultFiles() throws IOException {
        if (!Files.exists(COMMON_FILE)) {
            try (InputStream input = PigBinConfig.class.getResourceAsStream("/default_configs/starfantasy_pigworld/pig_bin/common.toml")) {
                if (input == null) throw new IOException("Missing default common.toml");
                Files.copy(input, COMMON_FILE);
            }
        }
        if (!Files.exists(SELL_PRICES_FILE)) {
            writeDefaultJsonResource(SELL_PRICES_FILE, "/default_configs/starfantasy_pigworld/pig_bin/sell_prices.json");
        }
        if (!Files.exists(SHOP_FILE)) {
            writeDefaultJsonResource(SHOP_FILE, "/default_configs/starfantasy_pigworld/pig_bin/shop.json");
        }
        ensureMergedDefaultJsonResource(GACHA_FILE, "/default_configs/starfantasy_pigworld/pig_bin/gacha.json");
    }

    private static void writeDefaultJsonResource(Path path, String resourcePath) throws IOException {
        writeJson(path, readDefaultJsonResource(resourcePath));
    }

    private static void ensureMergedDefaultJsonResource(Path path, String resourcePath) throws IOException {
        JsonElement defaultJson = readDefaultJsonResource(resourcePath);
        if (!Files.exists(path)) {
            writeJson(path, defaultJson);
            return;
        }

        JsonObject userJson = readObject(path);
        if (defaultJson.isJsonObject() && mergeMissingFields(defaultJson.getAsJsonObject(), userJson)) {
            writeJson(path, userJson);
        }
    }

    private static JsonElement readDefaultJsonResource(String resourcePath) throws IOException {
        try (InputStream input = PigBinConfig.class.getResourceAsStream(resourcePath)) {
            if (input == null) {
                throw new IOException("Missing default config resource: " + resourcePath);
            }
            String json = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            return JsonParser.parseString(json);
        }
    }

    private static boolean mergeMissingFields(JsonObject defaults, JsonObject user) {
        boolean changed = false;
        for (Map.Entry<String, JsonElement> entry : defaults.entrySet()) {
            String key = entry.getKey();
            JsonElement defaultValue = entry.getValue();
            JsonElement userValue = user.get(key);
            if (userValue == null) {
                user.add(key, defaultValue.deepCopy());
                changed = true;
            } else if (defaultValue.isJsonObject() && userValue.isJsonObject()) {
                changed |= mergeMissingFields(defaultValue.getAsJsonObject(), userValue.getAsJsonObject());
            }
        }
        return changed;
    }

    private static Map<ResourceLocation, Long> parseSellPrices(JsonObject root) {
        Map<ResourceLocation, Long> parsed = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
            ResourceLocation itemId = ResourceLocation.tryParse(entry.getKey());
            if (itemId == null) {
                throw new IllegalArgumentException("Invalid sell item id: " + entry.getKey());
            }
            parsed.put(itemId, integerMoneyValue(entry.getValue(), "sell price for " + entry.getKey()));
        }
        return parsed;
    }

    private static List<ShopTab> parseShop(JsonObject root) {
        List<ShopTab> parsedTabs = new ArrayList<>();
        JsonObject tabs = object(root, "tabs");
        if (tabs.size() > MAX_SHOP_TABS) {
            throw new IllegalArgumentException("shop.json supports at most " + MAX_SHOP_TABS + " tabs");
        }
        for (Map.Entry<String, JsonElement> tabEntry : tabs.entrySet()) {
            JsonObject tabJson = tabEntry.getValue().getAsJsonObject();
            String name = ShopLabel.read(tabJson, "name", tabEntry.getKey());
            List<ShopEntry> entries = new ArrayList<>();
            JsonArray items = array(tabJson, "entries");
            for (int i = 0; i < items.size(); i++) {
                JsonElement entryElement = items.get(i);
                if (!entryElement.isJsonObject()) {
                    throw new IllegalArgumentException("Shop entry must be an object: " + tabEntry.getKey() + "[" + i + "]");
                }
                entries.add(parseShopEntry(entryElement.getAsJsonObject(), "shop entry " + tabEntry.getKey() + "[" + i + "]"));
            }
            parsedTabs.add(new ShopTab(tabEntry.getKey(), name, entries));
        }
        return parsedTabs;
    }

    private static ShopEntry parseShopEntry(JsonObject itemJson, String label) {
        String itemText = stringValue(itemJson, "item", "");
        ResourceLocation itemId = ResourceLocation.tryParse(itemText);
        if (itemId == null) {
            throw new IllegalArgumentException("Invalid shop item id in " + label + ": " + itemText);
        }
        long price = integerMoneyValue(itemJson.get("price"), "shop price for " + label);
        int unitCount = Math.max(1, intValue(itemJson, "unit_count", 1));
        String displayName = ShopLabel.read(itemJson, "show_name", "");
        CompoundTag tag = parseNbt(itemJson.get("nbt"), label + " nbt");
        return new ShopEntry(itemId, price, unitCount, tag, displayName);
    }

    private static CompoundTag parseNbt(JsonElement element, String label) {
        if (element == null || element.isJsonNull()) {
            return null;
        }
        if (!element.isJsonObject()) {
            throw new IllegalArgumentException("NBT must be a JSON object: " + label);
        }
        return jsonObjectToCompound(element.getAsJsonObject(), label);
    }

    private static CompoundTag jsonObjectToCompound(JsonObject object, String label) {
        CompoundTag compound = new CompoundTag();
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            compound.put(entry.getKey(), jsonToTag(entry.getValue(), label + "." + entry.getKey()));
        }
        return compound;
    }

    private static Tag jsonToTag(JsonElement element, String label) {
        if (element == null || element.isJsonNull()) {
            return StringTag.valueOf("");
        }
        if (element.isJsonObject()) {
            return jsonObjectToCompound(element.getAsJsonObject(), label);
        }
        if (element.isJsonArray()) {
            ListTag list = new ListTag();
            for (JsonElement child : element.getAsJsonArray()) {
                list.add(jsonToTag(child, label + "[]"));
            }
            return list;
        }
        JsonPrimitive primitive = element.getAsJsonPrimitive();
        if (primitive.isBoolean()) {
            return ByteTag.valueOf(primitive.getAsBoolean());
        }
        if (primitive.isNumber()) {
            String numberText = primitive.getAsString();
            if (numberText.contains(".") || numberText.contains("e") || numberText.contains("E")) {
                return DoubleTag.valueOf(primitive.getAsDouble());
            }
            long value = primitive.getAsLong();
            if (value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE) {
                return IntTag.valueOf((int) value);
            }
            return LongTag.valueOf(value);
        }
        return StringTag.valueOf(primitive.getAsString());
    }

    private static Map<Integer, List<GachaReward>> parseGacha(JsonObject root) {
        Map<Integer, List<GachaReward>> parsedRewards = new LinkedHashMap<>();
        JsonObject rewards = object(root, "rewards");
        for (int rarity = 1; rarity <= 4; rarity++) {
            JsonElement rewardsElement = rewards.get(Integer.toString(rarity));
            if (rewardsElement == null || !rewardsElement.isJsonArray()) {
                throw new IllegalArgumentException("Missing gacha rewards for rarity " + rarity);
            }
            List<GachaReward> rarityRewards = new ArrayList<>();
            JsonArray rewardArray = rewardsElement.getAsJsonArray();
            for (JsonElement rewardElement : rewardArray) {
                rarityRewards.add(parseGachaReward(rewardElement.getAsString(), rarity));
            }
            if (rarityRewards.isEmpty()) {
                throw new IllegalArgumentException("Gacha rewards cannot be empty for rarity " + rarity);
            }
            parsedRewards.put(rarity, Collections.unmodifiableList(rarityRewards));
        }
        return parsedRewards;
    }

    private static GachaReward parseGachaReward(String text, int rarity) {
        String trimmed = text == null ? "" : text.trim();
        int count = 1;
        String itemText = trimmed;
        int split = trimmed.indexOf('x');
        if (split > 0) {
            String countText = trimmed.substring(0, split).trim();
            String rest = trimmed.substring(split + 1).trim();
            if (countText.matches("\\d+") && !rest.isBlank()) {
                count = clamp(Integer.parseInt(countText), 1, 999);
                itemText = rest;
            }
        }
        ResourceLocation itemId = ResourceLocation.tryParse(itemText);
        if (itemId == null) {
            throw new IllegalArgumentException("Invalid gacha reward item at rarity " + rarity + ": " + text);
        }
        return new GachaReward(itemId, count);
    }

    private static void applyGacha(Map<Integer, List<GachaReward>> rewards) {
        gachaRewards.clear();
        gachaRewards.putAll(rewards);
    }

    private static void applyCommon(PigBinCommonConfig config) {
        settlementStartTime = config.startTime();
        settlementEndTime = config.endTime();
        maxBinsPerPlayer = config.maxBins();
        initialSellSlots = config.initialSlots();
        unitsPerCoin = config.unitsPerCoin();
        inflationDecreasePercentPerRepeat = config.decreasePercent();
        inflationMinimumPricePercent = config.minimumPercent();
        gachaSingleCost = config.gacha().singleCost();
        gachaTargetRequiredHits = config.gacha().targetRequiredHits();
        for (int rarity = 1; rarity <= 4; rarity++) {
            var rule = config.gacha().rarities().get(rarity - 1);
            gachaWeights[rarity] = rule.weight();
            gachaPity[rarity] = rule.pity();
        }
    }

    private static JsonObject readObject(Path path) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static void writeJson(Path path, JsonElement element) throws IOException {
        try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            GSON.toJson(element, writer);
        }
    }

    private static JsonObject object(JsonObject root, String key) {
        JsonElement element = root.get(key);
        if (element == null || !element.isJsonObject()) {
            return new JsonObject();
        }
        return element.getAsJsonObject();
    }

    private static JsonArray array(JsonObject root, String key) {
        JsonElement element = root.get(key);
        if (element == null || !element.isJsonArray()) {
            return new JsonArray();
        }
        return element.getAsJsonArray();
    }

    private static int intValue(JsonObject object, String key, int fallback) {
        JsonElement element = object.get(key);
        return element == null ? fallback : element.getAsInt();
    }

    private static String stringValue(JsonObject object, String key, String fallback) {
        JsonElement element = object.get(key);
        return element == null ? fallback : element.getAsString();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static long integerMoneyValue(JsonElement element, String label) {
        if (element == null) {
            throw new IllegalArgumentException("Missing integer money value: " + label);
        }
        try {
            String text = element.getAsString().trim();
            if (!text.matches("\\d+")) {
                throw new IllegalArgumentException("Money value must be a plain integer: " + label + " = " + element);
            }
            return Long.parseLong(text);
        } catch (NumberFormatException | ArithmeticException error) {
            throw new IllegalArgumentException("Invalid integer money value: " + label + " = " + element, error);
        }
    }

}
