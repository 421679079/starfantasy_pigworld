package com.starfantasy.pigworld.client;

import com.starfantasy.pigworld.generator.PigGeneratorMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class PigGeneratorScreen extends AbstractContainerScreen<PigGeneratorMenu> {
    private static final ResourceLocation FURNACE = ResourceLocation.withDefaultNamespace("textures/gui/container/furnace.png");
    private static final String TEXT_KEY = "gui.starfantasy_pigworld.pig_generator.";
    private static final int DEFAULT_LABEL_COLOR = 0x404040;
    private int titleColor = DEFAULT_LABEL_COLOR;

    public PigGeneratorScreen(PigGeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 150;
        inventoryLabelY = 56;
    }

    @Override
    protected void init() {
        super.init();
        titleColor = DEFAULT_LABEL_COLOR;
        playerInventoryTitle.getVisualOrderText().accept((index, style, codePoint) -> {
            if (style.getColor() != null) titleColor = style.getColor().getValue();
            return false;
        });
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, titleColor, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, DEFAULT_LABEL_COLOR, false);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        CitizenGuiTextures.generatorPanel(graphics, leftPos, topPos);
        for (int i = 0; i < PigGeneratorMenu.MACHINE_SLOTS; i++) {
            var slot = menu.getSlot(i);
            CitizenGuiTextures.slot(graphics, leftPos + slot.x, topPos + slot.y);
        }
        graphics.blit(FURNACE, leftPos + 19, topPos + 17, 56, 36, 14, 14);
        graphics.blit(FURNACE, leftPos + 42, topPos + 31, 79, 34, 24, 17);
        int flame = (menu.fuelRatio() * 14 + 999) / 1000;
        if (flame > 0) {
            graphics.blit(FURNACE, leftPos + 19, topPos + 31 - flame, 176, 14 - flame, 14, flame);
        }
        int arrow = menu.productionRatio() * 24 / 1000;
        if (arrow > 0) graphics.blit(FURNACE, leftPos + 42, topPos + 31, 176, 14, arrow, 17);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (isHovering(19, 17, 14, 14, mouseX, mouseY)) {
            graphics.renderTooltip(font, menu.fuelSeconds() > 0
                    ? Component.translatable(TEXT_KEY + "fuel_time", menu.fuelSeconds())
                    : Component.translatable(TEXT_KEY + "fuel_hint"), mouseX, mouseY);
        }
    }
}
