package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.enchantment.EnchantmentConfig;
import com.starfantasy.pigworld.enchantment.UnbreakableEnchantment;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantRandomlyFunction.class)
abstract class UnbreakableRandomLootMixin {
    @Shadow @Final private List<Enchantment> enchantments;

    @Shadow
    private static ItemStack enchantItem(ItemStack stack, Enchantment enchantment, RandomSource random) {
        throw new AssertionError();
    }

    @Inject(method = "run", at = @At("HEAD"), cancellable = true)
    private void starfantasy$filterLootPool(ItemStack stack, LootContext context,
                                           CallbackInfoReturnable<ItemStack> cir) {
        if (EnchantmentConfig.allowUnbreakableLoot() || (!enchantments.isEmpty()
                && enchantments.stream().noneMatch(UnbreakableEnchantment.class::isInstance))) {
            return;
        }
        var pool = enchantments.isEmpty()
                ? ForgeRegistries.ENCHANTMENTS.getValues().stream()
                    .filter(Enchantment::isDiscoverable)
                    .filter(enchantment -> stack.is(Items.BOOK) || enchantment.canEnchant(stack))
                : enchantments.stream();
        List<Enchantment> candidates = pool
                .filter(enchantment -> !(enchantment instanceof UnbreakableEnchantment))
                .toList();
        cir.setReturnValue(candidates.isEmpty() ? stack
                : enchantItem(stack, candidates.get(context.getRandom().nextInt(candidates.size())), context.getRandom()));
    }
}
