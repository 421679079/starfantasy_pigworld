package com.starfantasy.pigworld.pigbin.gacha;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public final class GachaReward {
    private final ResourceLocation itemId;
    private final int count;

    public GachaReward(ResourceLocation itemId, int count) {
        this.itemId = itemId;
        this.count = Math.max(1, count);
    }

    public ResourceLocation itemId() {
        return itemId;
    }

    public int count() {
        return count;
    }

    public ItemStack createStack(int amount) {
        if (!ForgeRegistries.ITEMS.containsKey(itemId)) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(ForgeRegistries.ITEMS.getValue(itemId), Math.max(1, amount));
    }
}
