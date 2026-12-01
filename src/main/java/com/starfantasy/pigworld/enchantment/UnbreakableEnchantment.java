package com.starfantasy.pigworld.enchantment;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;

public final class UnbreakableEnchantment extends Enchantment {
    public UnbreakableEnchantment() {
        super(Rarity.VERY_RARE, EnchantmentCategory.BREAKABLE, EquipmentSlot.values());
    }

    @Override
    public Rarity getRarity() {
        return EnchantmentConfig.unbreakableRarity();
    }

    @Override
    public int getMinCost(int level) {
        return 25;
    }

    @Override
    public int getMaxCost(int level) {
        // At table level 30, high-enchantability materials can roll a higher modified level.
        return 75;
    }

    @Override
    public boolean canEnchant(ItemStack stack) {
        return stack.getMaxDamage() > 0;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack) {
        // isDamageableItem() returns false for already-unbreakable equipment.
        return canEnchant(stack);
    }

    @Override
    public boolean isDiscoverable() {
        return !UnbreakableSelection.isFiltering();
    }

    @Override
    public boolean isTradeable() {
        return EnchantmentConfig.allowUnbreakableTrading();
    }
}
