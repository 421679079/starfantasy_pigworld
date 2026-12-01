package com.starfantasy.pigworld.generator;

import com.google.common.hash.Hashing;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.starfantasy.pigworld.PigWorldMod;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

@Mod.EventBusSubscriber(modid = PigWorldMod.ID)
public final class PigGeneratorConfig {
    static final float DEFAULT_SCALE = 0.5F;
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final List<String> MINERAL_RECIPES = List.of(
            "qunyou_iron", "qunyou_copper", "qunyou_lapis", "qunyou_redstone",
            "qunyou_diamond", "qunyou_netherite", "qunyou_rainbow");
    // Hash of the 0.2.118 bundled rainbow recipe with normalized line endings.
    private static final String PREVIOUS_DEFAULT_RAINBOW_HASH =
            "eaa8d6c90bec328f6e5daa968810b05f66f4aaab33faced36c75131f3ebd3d47";
    // Hash of the bundled copper recipe through 0.2.119.
    private static final String PREVIOUS_DEFAULT_COPPER_HASH =
            "39b6efc5db0561a79dbdca58e3ad2e57b20bb4fe4ebfd7b28f82701ecbfa473b";
    private static Map<ResourceLocation, Entry> entries = Map.of();

    @SubscribeEvent
    public static void onServerStart(ServerAboutToStartEvent event) {
        Path config = FMLPaths.CONFIGDIR.get();
        Path directory = config.resolve(PigWorldMod.ID).resolve("pig_generator");
        try {
            Path previous = config.resolve("pig_generator");
            if (Files.notExists(directory) && Files.isDirectory(previous)) {
                Files.createDirectories(directory.getParent());
                Files.move(previous, directory);
            }
            installDefaults(directory.resolve(PigWorldMod.ID));
        } catch (IOException e) {
            LOGGER.warn("Could not prepare the pig generator configuration in {}", directory, e);
        }
        entries = load(directory);
    }

    static void installDefaults(Path defaults) throws IOException {
        Path seeded = defaults.resolve(".builtin-recipes-1");
        if (Files.notExists(seeded)) {
            boolean firstStart = Files.notExists(defaults);
            Files.createDirectories(defaults);
            // Older installs already had a gold recipe. Its absence there can be intentional.
            if (firstStart) copyRecipe(defaults, "qunyou_gold");
            for (String entity : MINERAL_RECIPES) copyRecipe(defaults, entity);
            Files.writeString(seeded, "");
        }

        Path coalSeeded = defaults.resolve(".builtin-recipes-2");
        if (Files.notExists(coalSeeded)) {
            copyRecipe(defaults, "qunyou_coal");
            updateDefaultRecipe(defaults, "qunyou_rainbow", PREVIOUS_DEFAULT_RAINBOW_HASH);
            Files.writeString(coalSeeded, "");
        }

        Path copperUpdated = defaults.resolve(".builtin-recipes-3");
        if (Files.notExists(copperUpdated)) {
            updateDefaultRecipe(defaults, "qunyou_copper", PREVIOUS_DEFAULT_COPPER_HASH);
            Files.writeString(copperUpdated, "");
        }
    }

    private static void copyRecipe(Path defaults, String entity) throws IOException {
        String name = entity + ".json";
        Path target = defaults.resolve(name);
        if (Files.exists(target)) return;
        try (InputStream resource = bundledRecipe(name)) {
            Files.copy(resource, target);
        }
    }

    private static void updateDefaultRecipe(Path defaults, String entity, String previousHash) throws IOException {
        String name = entity + ".json";
        Path target = defaults.resolve(name);
        if (!Files.isRegularFile(target)) return;
        String original = Files.readString(target).replace("\r\n", "\n").strip();
        if (!Hashing.sha256().hashString(original, StandardCharsets.UTF_8).toString()
                .equals(previousHash)) return;

        Path replacement = Files.createTempFile(defaults, entity + "-", ".tmp");
        try (InputStream resource = bundledRecipe(name)) {
            Files.copy(resource, replacement, StandardCopyOption.REPLACE_EXISTING);
            try {
                Files.move(replacement, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(replacement, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(replacement);
        }
    }

    private static InputStream bundledRecipe(String name) throws IOException {
        String bundled = "/config_defaults/pig_generator/" + PigWorldMod.ID + "/" + name;
        InputStream resource = PigGeneratorConfig.class.getResourceAsStream(bundled);
        if (resource == null) throw new IOException("Missing bundled recipe " + bundled);
        return resource;
    }

    static @Nullable Entry get(@Nullable ResourceLocation id) {
        return id == null ? null : entries.get(id);
    }

    static Map<ResourceLocation, Entry> load(Path directory) {
        Map<ResourceLocation, Entry> result = new HashMap<>();
        try (Stream<Path> namespaces = Files.list(directory)) {
            namespaces.filter(Files::isDirectory).forEach(namespace -> {
                try (Stream<Path> files = Files.list(namespace)) {
                    files.filter(Files::isRegularFile).filter(file -> file.getFileName().toString().endsWith(".json"))
                            .forEach(file -> loadEntry(file, result));
                } catch (IOException e) {
                    LOGGER.warn("Could not read pig generator recipes in {}", namespace, e);
                }
            });
        } catch (IOException e) {
            LOGGER.warn("Could not read pig generator configuration in {}", directory, e);
        }
        return Map.copyOf(result);
    }

    private static void loadEntry(Path file, Map<ResourceLocation, Entry> result) {
        String name = file.getFileName().toString();
        try (var reader = Files.newBufferedReader(file)) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(file.getParent().getFileName().toString(),
                    name.substring(0, name.length() - ".json".length()));
            if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
                LOGGER.warn("Skipping pig generator configuration for unknown entity {} in {}", id, file);
                return;
            }
            result.put(id, parse(JsonParser.parseReader(reader).getAsJsonObject()));
        } catch (IOException | RuntimeException e) {
            LOGGER.warn("Skipping invalid pig generator configuration {}: {}", file, e.getMessage());
        }
    }

    static Entry parse(JsonObject root) {
        float scale = GsonHelper.getAsFloat(root, "display_scale", DEFAULT_SCALE);
        if (!Float.isFinite(scale) || scale <= 0) {
            throw new IllegalArgumentException("display_scale must be finite and positive");
        }
        int ticks = integer(root, "production_ticks");
        if (ticks <= 0) throw new IllegalArgumentException("production_ticks must be positive");

        List<Loot> rewards = new ArrayList<>();
        int totalWeight = 0;
        for (JsonElement element : GsonHelper.getAsJsonArray(root, "loot")) {
            JsonObject reward = element.getAsJsonObject();
            ResourceLocation itemId = ResourceLocation.parse(GsonHelper.getAsString(reward, "item"));
            Item item = BuiltInRegistries.ITEM.getOptional(itemId)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown item " + itemId));
            int weight = integer(reward, "weight");
            int min = item == Items.AIR ? 0 : integer(reward, "min");
            int max = item == Items.AIR ? 0 : integer(reward, "max");
            if (weight <= 0 || min < 0 || max < min) {
                throw new IllegalArgumentException("Invalid weight or count range for " + itemId);
            }
            totalWeight = Math.addExact(totalWeight, weight);
            rewards.add(new Loot(item, min, max, totalWeight));
        }
        if (rewards.isEmpty()) throw new IllegalArgumentException("loot must contain at least one entry");
        return new Entry(scale, ticks, List.copyOf(rewards), totalWeight);
    }

    private static int integer(JsonObject object, String field) {
        JsonElement value = object.get(field);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException(field + " must be an integer");
        }
        return value.getAsBigDecimal().intValueExact();
    }

    record Loot(Item item, int min, int max, int cumulativeWeight) {
        ItemStack roll(RandomSource random) {
            if (item == Items.AIR) return ItemStack.EMPTY;
            int range = max - min;
            int count = range == 0 ? min
                    : min + (range == Integer.MAX_VALUE ? random.nextInt() >>> 1 : random.nextInt(range + 1));
            return count == 0 ? ItemStack.EMPTY : new ItemStack(item, count);
        }
    }

    record Entry(float scale, int ticks, List<Loot> loot, int totalWeight) {
        ItemStack roll(RandomSource random) {
            int choice = random.nextInt(totalWeight);
            for (Loot reward : loot) {
                if (choice < reward.cumulativeWeight()) return reward.roll(random);
            }
            return ItemStack.EMPTY;
        }
    }
}
