package com.starfantasy.pigworld.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.starfantasy.pigworld.accessory.AccessoryItems;
import com.starfantasy.pigworld.accessory.AccessoryType;
import com.starfantasy.pigworld.fluid.FluidNetwork;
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
public final class AccessoryControls {
    private static final KeyMapping TOGGLE = new KeyMapping("key.starfantasy_pigworld.fluid_toggle",
        KeyConflictContext.IN_GAME, KeyModifier.ALT, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K,
        PigWorldMod.WORLD.location().toLanguageKey("dimension"));

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        while (TOGGLE.consumeClick()) {
            if (mc.screen == null && mc.player != null)
                FluidNetwork.toggle();
        }
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        for (var type : AccessoryType.values()) {
            if (!event.getItemStack().is(AccessoryItems.get(type))) continue;
            var lines = event.getToolTip();
            int index = Math.min(1, lines.size());
            for (var description : type.descriptionLines()) {
                lines.add(index++, description.withStyle(ChatFormatting.GRAY));
            }
            if (type.isBrooch()) {
                lines.add(index, Component.translatable("tooltip.starfantasy_pigworld.fluid_toggle",
                    TOGGLE.getTranslatedKeyMessage()).withStyle(ChatFormatting.AQUA));
            }
            return;
        }
    }

    @Mod.EventBusSubscriber(modid = PigWorldMod.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event) { event.register(TOGGLE); }
    }
}
