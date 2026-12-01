package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.enchantment.EnchantmentConfig;
import com.starfantasy.pigworld.enchantment.UnbreakableSelection;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EnchantmentMenu.class)
abstract class UnbreakableTableMixin {
    @Redirect(method = "getEnchantmentList", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;selectEnchantment(Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/item/ItemStack;IZ)Ljava/util/List;"))
    private List<EnchantmentInstance> pigworld$selectTableEnchantments(RandomSource random, ItemStack stack, int power, boolean treasure) {
        if (EnchantmentConfig.allowUnbreakableTable()) {
            return EnchantmentHelper.selectEnchantment(random, stack, power, treasure);
        }
        return UnbreakableSelection.withoutUnbreakable(
                () -> EnchantmentHelper.selectEnchantment(random, stack, power, treasure));
    }
}
