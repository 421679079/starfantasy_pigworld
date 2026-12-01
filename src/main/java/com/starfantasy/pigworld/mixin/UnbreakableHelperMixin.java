package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.enchantment.UnbreakableState;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EnchantmentHelper.class)
abstract class UnbreakableHelperMixin {
    @Inject(method = "setEnchantments", at = @At("RETURN"))
    private static void starfantasy$afterSetEnchantments(Map<Enchantment, Integer> enchantments,
                                                        ItemStack stack, CallbackInfo ci) {
        UnbreakableState.synchronize(stack);
    }
}
