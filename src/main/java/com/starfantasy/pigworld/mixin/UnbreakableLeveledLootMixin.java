package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.enchantment.EnchantmentConfig;
import com.starfantasy.pigworld.enchantment.UnbreakableSelection;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.storage.loot.functions.EnchantWithLevelsFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EnchantWithLevelsFunction.class)
abstract class UnbreakableLeveledLootMixin {
    @Redirect(method = "run", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;enchantItem(Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/item/ItemStack;IZ)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack starfantasy$enchantLoot(RandomSource random, ItemStack stack, int power, boolean treasure) {
        if (EnchantmentConfig.allowUnbreakableLoot()) {
            return EnchantmentHelper.enchantItem(random, stack, power, treasure);
        }
        return UnbreakableSelection.withoutUnbreakable(
                () -> EnchantmentHelper.enchantItem(random, stack, power, treasure));
    }
}
