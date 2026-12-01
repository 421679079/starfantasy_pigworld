package com.starfantasy.pigworld.accessory;

import com.starfantasy.pigworld.PigWorldMod;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = PigWorldMod.ID)
public final class MiningGloves {
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void mining(PlayerEvent.BreakSpeed event) {
        var player = event.getEntity();
        if (event.getNewSpeed() <= 0) return;
        boolean combined = AccessoryEvents.equipped(player, AccessoryType.BOUNDLESS_GLOVES);
        float speed = event.getNewSpeed();
        // These are the two vanilla 1.20.1 divisors, applied before BreakSpeed fires.
        // Aqua Affinity already cancels the underwater penalty.
        if (player.isEyeInFluid(FluidTags.WATER) && !EnchantmentHelper.hasAquaAffinity(player)
            && (combined || AccessoryEvents.equipped(player, AccessoryType.TIDEWORKER_GLOVES))) speed *= 5;
        if (!player.onGround()
            && (combined || AccessoryEvents.equipped(player, AccessoryType.SKYWORKER_GLOVES))) speed *= 5;
        event.setNewSpeed(speed);
    }

    private MiningGloves() {}
}
