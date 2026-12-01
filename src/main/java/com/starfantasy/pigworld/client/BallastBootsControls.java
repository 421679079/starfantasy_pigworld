package com.starfantasy.pigworld.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.starfantasy.pigworld.BallastBoots;
import com.starfantasy.pigworld.FlightNetwork;
import com.starfantasy.pigworld.PigWorldContent;
import com.starfantasy.pigworld.PigWorldMod;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = PigWorldMod.ID, value = Dist.CLIENT)
public final class BallastBootsControls {
    private static final KeyMapping TOGGLE = new KeyMapping("key.starfantasy_pigworld.toggle_ballast",
        KeyConflictContext.IN_GAME, KeyModifier.ALT, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C,
        PigWorldMod.WORLD.location().toLanguageKey("dimension"));

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        while (TOGGLE.consumeClick()) {
            if (mc.screen == null && mc.player != null && !BallastBoots.wornBy(mc.player).isEmpty())
                FlightNetwork.CHANNEL.sendToServer(new FlightNetwork.ToggleBallast());
        }
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        if (!event.getItemStack().is(PigWorldContent.BALLAST_BOOTS.get())) return;
        var lines = event.getToolTip();
        int line = Math.min(1, lines.size());
        lines.add(line, Component.translatable("tooltip.starfantasy_pigworld.ballast_walk").withStyle(ChatFormatting.GRAY));
        lines.add(line + 1, Component.translatable("tooltip.starfantasy_pigworld.ballast_toggle",
            TOGGLE.getTranslatedKeyMessage()).withStyle(ChatFormatting.GRAY));
    }

    @Mod.EventBusSubscriber(modid = PigWorldMod.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event) { event.register(TOGGLE); }
    }
}
