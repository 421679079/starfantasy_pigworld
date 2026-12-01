package com.starfantasy.pigworld;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class BallastBoots {
    private static final String ENABLED = "BallastEnabled";

    private BallastBoots() {}

    public static Item create() {
        return DivingGear.BOOTS.createItem();
    }

    public static ItemStack wornBy(Player player) {
        return DivingGear.BOOTS.wornBy(player);
    }

    public static boolean walkingInWater(LivingEntity entity) {
        if (!(entity instanceof Player player) || !player.isInWater() || player.isPassenger()
            || player.isSpectator() || player.getAbilities().flying || player.isFallFlying()) return false;
        ItemStack stack = wornBy(player);
        return stack.hasTag() && stack.getTag().getBoolean(ENABLED);
    }

    public static void toggle(Player player) {
        ItemStack stack = wornBy(player);
        if (stack.isEmpty()) return;
        var tag = stack.getOrCreateTag();
        boolean enabled = !tag.getBoolean(ENABLED);
        tag.putBoolean(ENABLED, enabled);
        player.displayClientMessage(Component.translatable(enabled
            ? "message.starfantasy_pigworld.ballast_on" : "message.starfantasy_pigworld.ballast_off"), true);
    }

}
