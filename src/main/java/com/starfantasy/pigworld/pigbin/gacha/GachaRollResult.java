package com.starfantasy.pigworld.pigbin.gacha;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public final class GachaRollResult {
    private final int rarity;
    private final ResourceLocation itemId;
    private final int count;

    public GachaRollResult(int rarity, ResourceLocation itemId, int count) {
        this.rarity = Math.max(1, Math.min(4, rarity));
        this.itemId = itemId;
        this.count = Math.max(1, count);
    }

    public int rarity() {
        return rarity;
    }

    public ResourceLocation itemId() {
        return itemId;
    }

    public int count() {
        return count;
    }

    public ItemStack createStack() {
        if (!ForgeRegistries.ITEMS.containsKey(itemId)) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(ForgeRegistries.ITEMS.getValue(itemId), count);
    }
}
