package com.starfantasy.pigworld.pigbin.client;

import com.starfantasy.pigworld.pigbin.menu.BigPigBinGachaHistoryMenu;
import com.starfantasy.pigworld.pigbin.network.OpenGachaPacket;
import com.starfantasy.pigworld.pigbin.network.PigBinNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;

public final class BigPigBinGachaHistoryScreen extends AbstractContainerScreen<BigPigBinGachaHistoryMenu> {
    private static final int TEXT_X = 28;
    private static final int COUNT_Y = 48;
    private static final int LINE_HEIGHT = 12;

    public BigPigBinGachaHistoryScreen(BigPigBinGachaHistoryMenu menu, Inventory inventory, Component title) {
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
        PigBinTheme.panel(guiGraphics, leftPos + 18, topPos + 39, 280, 89);
        PigBinTheme.panel(guiGraphics, leftPos + 18, topPos + 134, 280, 60);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, title, titleLabelX, titleLabelY, ShopButton.TEXT, false);
        renderHistory(guiGraphics);
    }

    private void renderHistory(GuiGraphics guiGraphics) {
        int y = COUNT_Y;
        for (int rarity = 4; rarity >= 1; rarity--) {
            guiGraphics.drawString(font, rarityCountLine(rarity), TEXT_X, y, 0xFFFFFFFF, false);
            y += LINE_HEIGHT;
        }

        long totalRolls = menu.totalRolls();
        guiGraphics.drawString(font, totalLine(totalRolls), TEXT_X, COUNT_Y + 60, 0xFFFFFFFF, false);

        var pityLines = new java.util.ArrayList<net.minecraft.util.FormattedCharSequence>();
        for (int rarity = 4; rarity >= 1; rarity--) {
            int target = menu.pityTarget(rarity);
            if (target <= 0) {
                continue;
            }
            pityLines.addAll(font.split(pityLine(rarity, target), 260));
        }
        int pityY = 141;
        int pityLineHeight = Math.max(9, Math.min(LINE_HEIGHT, 48 / Math.max(1, pityLines.size())));
        for (var line : pityLines) {
            guiGraphics.drawString(font, line, TEXT_X, pityY, ShopButton.TEXT, false);
            pityY += pityLineHeight;
        }
    }

    private Component rarityCountLine(int rarity) {
        return Component.empty()
                .append(rarityName(rarity).withStyle(rarityColor(rarity)))
                .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_rarity_separator").withStyle(rarityColor(rarity)))
                .append(Component.literal(String.valueOf(menu.count(rarity))).withStyle(ChatFormatting.WHITE));
    }

    private Component totalLine(long totalRolls) {
        return Component.empty()
                .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_history_total").withStyle(ChatFormatting.YELLOW))
                .append(Component.literal(String.valueOf(totalRolls)).withStyle(ChatFormatting.WHITE));
    }

    private Component pityLine(int rarity, int target) {
        int remaining = Math.max(1, target - menu.pityCounter(rarity));
        MutableComponent line = Component.empty()
                .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_history_pity_before").withStyle(ChatFormatting.WHITE))
                .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_history_pity_rolls", remaining).withStyle(ChatFormatting.AQUA))
                .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_history_pity_middle").withStyle(ChatFormatting.WHITE))
                .append(rarityName(rarity).withStyle(rarityColor(rarity)))
                .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_history_pity_after").withStyle(ChatFormatting.WHITE));
        if (rarity == 4) {
            if (menu.targetActive()) {
                int targetRemaining = Math.max(1, menu.targetRequiredHits() - menu.targetCounter());
                line.append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_history_target_active_before").withStyle(ChatFormatting.WHITE))
                        .append(Component.literal(String.valueOf(targetRemaining)).withStyle(ChatFormatting.YELLOW))
                        .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_history_target_active_middle").withStyle(ChatFormatting.WHITE))
                        .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_target_word").withStyle(ChatFormatting.YELLOW))
                        .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_history_target_active_after").withStyle(ChatFormatting.WHITE));
            } else {
                line.append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_history_target_empty_before").withStyle(ChatFormatting.WHITE))
                        .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_target_word").withStyle(ChatFormatting.YELLOW))
                        .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_history_target_empty_after").withStyle(ChatFormatting.WHITE));
            }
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

}
