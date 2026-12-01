package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.enchantment.UnbreakableState;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStack.class)
abstract class UnbreakableItemStackMixin {
    @Inject(method = "enchant", at = @At("RETURN"))
    private void starfantasy$afterEnchant(Enchantment enchantment, int level, CallbackInfo ci) {
        UnbreakableState.synchronize((ItemStack) (Object) this);
    }

    @Inject(method = "removeTagKey", at = @At("RETURN"))
    private void starfantasy$afterRemoveTag(String key, CallbackInfo ci) {
        if ("Enchantments".equals(key)) {
            UnbreakableState.synchronize((ItemStack) (Object) this);
        }
    }

    @Inject(method = "addTagElement", at = @At("RETURN"))
    private void starfantasy$afterSetTagElement(String key, Tag value, CallbackInfo ci) {
        if ("Enchantments".equals(key)) {
            UnbreakableState.synchronize((ItemStack) (Object) this);
        }
    }
}
