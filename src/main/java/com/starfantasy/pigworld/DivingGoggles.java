package com.starfantasy.pigworld;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingBreatheEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = PigWorldMod.ID)
public final class DivingGoggles {
    private static final String AIR_REMAINDER = PigWorldMod.ID + ":goggles_air_remainder";

    public static boolean activeUnderwater(LivingEntity wearer) {
        return wearer.isEyeInFluid(FluidTags.WATER) && !DivingGear.GOGGLES.wornBy(wearer).isEmpty();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void breathe(LivingBreatheEvent event) {
        var wearer = event.getEntity();
        int cost = event.getConsumeAirAmount();
        if (event.canBreathe() || cost <= 0 || wearer.getAirSupply() <= 0 || !activeUnderwater(wearer)) return;
        // Carry fractions of actual consumption, after Respiration and other breathing modifiers.
        var data = wearer.getPersistentData();
        long quarters = (long) cost + (data.getByte(AIR_REMAINDER) & 3);
        event.setConsumeAirAmount((int) (quarters / 4));
        data.putByte(AIR_REMAINDER, (byte) (quarters % 4));
    }
    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        if (event.getItemStack().is(PigWorldContent.DIVING_GOGGLES.get())) {
            var lines = event.getToolTip();
            lines.add(Math.min(1, lines.size()), Component.translatable("tooltip.starfantasy_pigworld.diving_goggles")
                .withStyle(ChatFormatting.GRAY));
        }
    }

    private DivingGoggles() {}
}
