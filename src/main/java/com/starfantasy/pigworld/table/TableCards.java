package com.starfantasy.pigworld.table;

import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class TableCards {
    private static final List<Item> ICONS = List.of(
            Items.APPLE, Items.CARROT, Items.BREAD, Items.COOKIE, Items.PUMPKIN_PIE, Items.MELON_SLICE,
            Items.SWEET_BERRIES, Items.GLOW_BERRIES, Items.BAKED_POTATO, Items.GOLDEN_CARROT,
            Items.COOKED_SALMON, Items.HONEY_BOTTLE, Items.CAKE, Items.BEETROOT, Items.CHORUS_FRUIT,
            Items.DIAMOND, Items.EMERALD, Items.AMETHYST_SHARD, Items.GOLD_INGOT, Items.IRON_INGOT,
            Items.COPPER_INGOT, Items.NETHERITE_INGOT, Items.LAPIS_LAZULI, Items.QUARTZ);

    private TableCards() {}

    public static Item icon(int id) { return ICONS.get(id - 1); }

    static int[] shuffledIcons(RandomSource random) {
        int[] ids = new int[ICONS.size()];
        for (int i = 0; i < ids.length; i++) ids[i] = i + 1;
        shuffle(ids, random);
        return ids;
    }

    static void shuffle(int[] values, RandomSource random) {
        for (int i = values.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int tmp = values[i]; values[i] = values[j]; values[j] = tmp;
        }
    }
}
