package com.starfantasy.pigworld.pigbin.client;

import com.starfantasy.pigworld.pigbin.menu.BigPigBinGachaRatesMenu;
import com.starfantasy.pigworld.pigbin.network.OpenGachaPacket;
import com.starfantasy.pigworld.pigbin.network.OpenGachaPoolPacket;
import com.starfantasy.pigworld.pigbin.network.PigBinNetwork;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;

public final class BigPigBinGachaRatesScreen extends AbstractContainerScreen<BigPigBinGachaRatesMenu> {
    private static final int TEXT_X = 28;
    private static final int ROW_Y = 54;
    private static final int ROW_STEP = 34;
    private static final int POOL_BUTTON_X = 224;
    private static final int POOL_BUTTON_WIDTH = 68;
    private static final int POOL_BUTTON_HEIGHT = 18;

    public BigPigBinGachaRatesScreen(BigPigBinGachaRatesMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 316;
        imageHeight = 232;
        titleLabelY = 13;
        titleLabelX = 38;
        inventoryLabelY = 1000;
    }

    @Override
    protected void init() {
        super.init();
        for (int rarity = 4; rarity >= 1; rarity--) {
            int buttonRarity = rarity;
            int row = 4 - rarity;
            addRenderableWidget(new TexturedButton(leftPos + POOL_BUTTON_X, topPos + ROW_Y + row * ROW_STEP - 5, POOL_BUTTON_WIDTH, POOL_BUTTON_HEIGHT,
                    Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_pool_button"),
                    button -> PigBinNetwork.channel.sendToServer(new OpenGachaPoolPacket(menu.pos(), buttonRarity))));
        }
        addRenderableWidget(new TexturedButton(leftPos + 124, topPos + 202, 68, 20,
                Component.translatable("screen.starfantasy_pigworld.big_pig_bin.back"),
                button -> PigBinNetwork.channel.sendToServer(new OpenGachaPacket(menu.pos()))));
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        PigBinTheme.shell(guiGraphics, leftPos, topPos, imageWidth, imageHeight);
        for (int i = 0; i < 4; i++) PigBinTheme.panel(guiGraphics, leftPos + 18, topPos + ROW_Y - 10 + i * ROW_STEP, 280, 27);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, title, titleLabelX, titleLabelY, ShopButton.TEXT, false);
        for (int rarity = 4; rarity >= 1; rarity--) {
            int row = 4 - rarity;
            guiGraphics.drawString(font, rateLine(rarity), TEXT_X, ROW_Y + row * ROW_STEP, 0xFFFFFFFF, false);
        }
    }

    private Component rateLine(int rarity) {
        int pity = menu.pityTarget(rarity);
        MutableComponent line = Component.empty()
                .append(rarityName(rarity).withStyle(rarityColor(rarity)))
                .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_rarity_separator").withStyle(rarityColor(rarity)))
                .append(Component.literal(formatPercent(menu.weight(rarity), menu.totalWeight())).withStyle(ChatFormatting.YELLOW));
        if (pity > 0) {
            line.append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_rates_pity_before").withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(String.valueOf(pity)).withStyle(ChatFormatting.YELLOW))
                    .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_rates_pity_after").withStyle(ChatFormatting.WHITE));
        }
        return line;
    }

    private MutableComponent rarityName(int rarity) {
        return Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_rarity_" + Math.max(1, Math.min(4, rarity)));
    }

    private ChatFormatting rarityColor(int rarity) {
        return switch (Math.max(1, Math.min(4, rarity))) {
            case 4 -> ChatFormatting.GOLD;
            case 3 -> ChatFormatting.LIGHT_PURPLE;
            case 2 -> ChatFormatting.AQUA;
            default -> ChatFormatting.GREEN;
        };
    }

    private String formatPercent(int value, int total) {
        if (total <= 0 || value <= 0) {
            return "0%";
        }
        double percent = Math.round(value * 1000.0D / total) / 10.0D;
        if (Math.abs(percent - Math.rint(percent)) < 0.00001D) {
            return String.format(Locale.ROOT, "%.0f%%", percent);
        }
        return String.format(Locale.ROOT, "%.1f%%", percent);
    }
}
