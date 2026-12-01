package com.starfantasy.pigworld.enchantment;

import com.starfantasy.pigworld.PigWorldMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class UnbreakableState {
    public static final String UNBREAKABLE = "Unbreakable";
    public static final String MANAGED = PigWorldMod.ID + ":unbreakable_managed";
    private static final String ENCHANTMENT_ID = PigWorldEnchantments.UNBREAKABLE_ID.toString();

    private UnbreakableState() {}

    public static void synchronize(ItemStack stack) {
        if (stack.isEmpty() || stack.is(Items.ENCHANTED_BOOK)) {
            return;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return;
        }
        if (hasEnchantment(tag) && stack.getMaxDamage() > 0) {
            // An existing Unbreakable flag may belong to another source.
            if (!tag.getBoolean(UNBREAKABLE)) {
                tag.putBoolean(UNBREAKABLE, true);
                tag.putBoolean(MANAGED, true);
            }
        } else if (tag.getBoolean(MANAGED)) {
            tag.remove(UNBREAKABLE);
            tag.remove(MANAGED);
        }
    }

    private static boolean hasEnchantment(CompoundTag tag) {
        ListTag enchantments = tag.getList("Enchantments", Tag.TAG_COMPOUND);
        for (int i = 0; i < enchantments.size(); i++) {
            CompoundTag enchantment = enchantments.getCompound(i);
            if (ENCHANTMENT_ID.equals(enchantment.getString("id")) && enchantment.getShort("lvl") > 0) {
                return true;
            }
        }
        return false;
    }
}
