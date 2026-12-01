package com.starfantasy.pigworld.pigbin.client;

import com.starfantasy.pigworld.pigbin.gacha.GachaReward;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinGachaPoolMenu;
import com.starfantasy.pigworld.pigbin.network.GachaTargetPacket;
import com.starfantasy.pigworld.pigbin.network.OpenGachaRatesPacket;
import com.starfantasy.pigworld.pigbin.network.PigBinNetwork;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class BigPigBinGachaPoolScreen extends AbstractContainerScreen<BigPigBinGachaPoolMenu> {
    private static final int LIST_X = 24;
    private static final int LIST_Y = 44;
    private static final int LIST_WIDTH = 262;
    private static final int LIST_HEIGHT = 124;
    private static final int ROW_HEIGHT = 24;
    private static final int VISIBLE_ROWS = 5;
    private static final int REWARD_TEXT_WIDTH = 160;
    private static final int TARGET_BUTTON_X = 220;
    private static final int TARGET_BUTTON_WIDTH = 64;
    private static final int TARGET_BUTTON_HEIGHT = 18;
    private static final int TARGET_HELP_X = LIST_X;
    private static final int TARGET_HELP_Y = 170;
    private static final int SCROLLBAR_X = 292;
    private static final int SCROLLBAR_Y = LIST_Y;
    private static final int SCROLLBAR_WIDTH = 8;
    private static final int SCROLLBAR_HEIGHT = VISIBLE_ROWS * ROW_HEIGHT - 2;

    private int scroll;
    private boolean draggingScrollBar;
    private final List<TexturedButton> targetButtons = new ArrayList<>();

    public BigPigBinGachaPoolScreen(BigPigBinGachaPoolMenu menu, Inventory inventory, Component title) {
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
        scroll = clamp(scroll, 0, maxScroll());
        targetButtons.clear();
        if (menu.rarity() == 4) {
            for (int row = 0; row < VISIBLE_ROWS; row++) {
                int buttonRow = row;
                TexturedButton button = new TexturedButton(leftPos + TARGET_BUTTON_X, topPos + LIST_Y + row * ROW_HEIGHT + 1, TARGET_BUTTON_WIDTH, TARGET_BUTTON_HEIGHT,
                        Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_target_set"),
                        ignored -> toggleTarget(buttonRow));
                targetButtons.add(button);
                addRenderableWidget(button);
            }
        }
        updateTargetButtons();
        addRenderableWidget(new TexturedButton(leftPos + 124, topPos + 202, 68, 20,
                Component.translatable("screen.starfantasy_pigworld.big_pig_bin.back"),
                button -> PigBinNetwork.channel.sendToServer(new OpenGachaRatesPacket(menu.pos()))));
    }

    public boolean isFor(BlockPos pos) {
        return menu.pos().equals(pos);
    }

    public void updateTarget(ResourceLocation targetItem, int targetCounter, int targetRequiredHits) {
        menu.updateTarget(targetItem, targetCounter, targetRequiredHits);
        updateTargetButtons();
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderTooltip(guiGraphics, mouseX, mouseY);
        ItemStack hoveredStack = hoveredRewardStack(mouseX, mouseY);
        if (!hoveredStack.isEmpty()) {
            guiGraphics.renderTooltip(font, hoveredStack, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        PigBinTheme.shell(guiGraphics, leftPos, topPos, imageWidth, imageHeight);
        renderListBackground(guiGraphics);
        renderScrollBar(guiGraphics);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, title.copy().withStyle(rarityColor(menu.rarity())), titleLabelX, titleLabelY, 0xFFFFFFFF, false);
        renderRewards(guiGraphics);
        renderTargetHelp(guiGraphics);
    }

    private void renderListBackground(GuiGraphics guiGraphics) {
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int y = topPos + LIST_Y + row * ROW_HEIGHT;
            PigBinTheme.panel(guiGraphics, leftPos + LIST_X, y, LIST_WIDTH, ROW_HEIGHT - 2);
        }
    }

    private void renderRewards(GuiGraphics guiGraphics) {
        List<GachaReward> rewards = menu.rewards();
        if (rewards.isEmpty()) {
            guiGraphics.drawString(font, Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_pool_empty").withStyle(ChatFormatting.GRAY), LIST_X, LIST_Y + 44, 0xFFFFFFFF, false);
            return;
        }

        int first = Math.min(scroll, maxScroll());
        int visible = Math.min(VISIBLE_ROWS, rewards.size() - first);
        for (int i = 0; i < visible; i++) {
            GachaReward reward = rewards.get(first + i);
            ItemStack stack = reward.createStack(reward.count());
            int y = LIST_Y + i * ROW_HEIGHT + 2;
            PigBinTheme.slot(guiGraphics, LIST_X + 4, y - 1);
            if (!stack.isEmpty()) {
                guiGraphics.renderItem(stack, LIST_X + 5, y);
                guiGraphics.renderItemDecorations(font, stack, LIST_X + 5, y);
                guiGraphics.drawString(font, trimToWidth(stack.getHoverName(), REWARD_TEXT_WIDTH), LIST_X + 28, y + 1, ShopButton.TEXT, false);
            } else {
                guiGraphics.drawString(font, trimToWidth(Component.literal(reward.itemId().toString()), REWARD_TEXT_WIDTH), LIST_X + 28, y + 1, ShopButton.TEXT, false);
            }
            guiGraphics.drawString(font, Component.literal("x" + reward.count()).withStyle(ChatFormatting.YELLOW), LIST_X + 28, y + 11, 0xFFFFFFFF, false);
        }
    }

    private void renderTargetHelp(GuiGraphics guiGraphics) {
        if (menu.rarity() != 4) {
            return;
        }
        int required = menu.targetRequiredHits();
        if (menu.targetItem() == null) {
            guiGraphics.drawString(font, Component.empty()
                    .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_target_help_empty_1a").withStyle(ChatFormatting.AQUA))
                    .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_target_word").withStyle(ChatFormatting.YELLOW))
                    .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_target_help_empty_1b").withStyle(ChatFormatting.AQUA))
                    .append(Component.literal(String.valueOf(required)).withStyle(ChatFormatting.YELLOW))
                    .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_target_help_empty_1c").withStyle(ChatFormatting.AQUA))
                    .append(rarityName(4).withStyle(rarityColor(4)))
                    .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_target_help_empty_1d").withStyle(ChatFormatting.AQUA)),
                    TARGET_HELP_X, TARGET_HELP_Y, 0xFFFFFFFF, false);
            guiGraphics.drawString(font, Component.empty()
                    .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_target_help_empty_2a").withStyle(ChatFormatting.AQUA))
                    .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_target_word").withStyle(ChatFormatting.YELLOW))
                    .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_target_help_empty_2b").withStyle(ChatFormatting.AQUA)),
                    TARGET_HELP_X, TARGET_HELP_Y + 11, 0xFFFFFFFF, false);
            return;
        }

        int remaining = Math.max(1, menu.targetRequiredHits() - menu.targetCounter());
        guiGraphics.drawString(font, Component.empty()
                .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_target_help_active_1a").withStyle(ChatFormatting.AQUA))
                .append(Component.literal(String.valueOf(remaining)).withStyle(ChatFormatting.YELLOW))
                .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_target_help_active_1b").withStyle(ChatFormatting.AQUA))
                .append(rarityName(4).withStyle(rarityColor(4)))
                .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_target_help_active_1c").withStyle(ChatFormatting.AQUA))
                .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_target_word").withStyle(ChatFormatting.YELLOW))
                .append(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_target_help_active_1d").withStyle(ChatFormatting.AQUA)),
                TARGET_HELP_X, TARGET_HELP_Y, 0xFFFFFFFF, false);
        guiGraphics.drawString(font, Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_target_help_active_2").withStyle(ChatFormatting.RED),
                TARGET_HELP_X, TARGET_HELP_Y + 11, 0xFFFFFFFF, false);
    }

    private void updateTargetButtons() {
        if (targetButtons.isEmpty()) {
            return;
        }
        int first = Math.min(scroll, maxScroll());
        for (int row = 0; row < targetButtons.size(); row++) {
            TexturedButton button = targetButtons.get(row);
            int index = first + row;
            boolean visible = menu.rarity() == 4 && index >= 0 && index < menu.rewards().size();
            button.visible = visible;
            button.active = visible;
            if (visible) {
                GachaReward reward = menu.rewards().get(index);
                button.setMessage(Component.translatable(menu.isTargeted(reward.itemId())
                        ? "screen.starfantasy_pigworld.big_pig_bin.gacha_target_cancel"
                        : "screen.starfantasy_pigworld.big_pig_bin.gacha_target_set"));
            }
        }
    }

    private void toggleTarget(int row) {
        int index = scroll + row;
        if (menu.rarity() != 4 || index < 0 || index >= menu.rewards().size()) {
            return;
        }
        PigBinNetwork.channel.sendToServer(new GachaTargetPacket(menu.pos(), menu.rewards().get(index).itemId()));
    }

    private void renderScrollBar(GuiGraphics guiGraphics) {
        if (maxScroll() <= 0) {
            return;
        }
        int x = leftPos + SCROLLBAR_X;
        int y = topPos + SCROLLBAR_Y;
        guiGraphics.fill(x, y, x + SCROLLBAR_WIDTH, y + SCROLLBAR_HEIGHT, 0xFF332A31);
        int thumbHeight = scrollThumbHeight();
        int thumbY = topPos + scrollThumbY();
        guiGraphics.fill(x + 1, thumbY, x + SCROLLBAR_WIDTH - 1, thumbY + thumbHeight, ShopButton.GOLD);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (isMouseOverList(mouseX, mouseY)) {
            int maxScroll = maxScroll();
            if (maxScroll > 0) {
                int direction = delta > 0.0D ? -1 : 1;
                scroll = clamp(scroll + direction, 0, maxScroll);
                updateTargetButtons();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && maxScroll() > 0 && isMouseOverScrollBar(mouseX, mouseY)) {
            draggingScrollBar = true;
            setScrollFromMouse(mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingScrollBar) {
            setScrollFromMouse(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && draggingScrollBar) {
            draggingScrollBar = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private boolean isMouseOverList(double mouseX, double mouseY) {
        return mouseX >= leftPos + LIST_X
                && mouseX < leftPos + LIST_X + LIST_WIDTH + SCROLLBAR_WIDTH + 4
                && mouseY >= topPos + LIST_Y
                && mouseY < topPos + LIST_Y + LIST_HEIGHT;
    }

    private boolean isMouseOverScrollBar(double mouseX, double mouseY) {
        return mouseX >= leftPos + SCROLLBAR_X
                && mouseX < leftPos + SCROLLBAR_X + SCROLLBAR_WIDTH
                && mouseY >= topPos + SCROLLBAR_Y
                && mouseY < topPos + SCROLLBAR_Y + SCROLLBAR_HEIGHT;
    }

    private void setScrollFromMouse(double mouseY) {
        int maxScroll = maxScroll();
        int thumbHeight = scrollThumbHeight();
        int track = Math.max(1, SCROLLBAR_HEIGHT - thumbHeight);
        double localY = mouseY - topPos - SCROLLBAR_Y - thumbHeight / 2.0D;
        scroll = clamp((int) Math.round(localY * maxScroll / track), 0, maxScroll);
        updateTargetButtons();
    }

    private ItemStack hoveredRewardStack(int mouseX, int mouseY) {
        int relativeX = mouseX - leftPos;
        int relativeY = mouseY - topPos;
        if (relativeX < LIST_X || relativeX >= LIST_X + LIST_WIDTH || relativeY < LIST_Y || relativeY >= LIST_Y + LIST_HEIGHT) {
            return ItemStack.EMPTY;
        }
        int row = (relativeY - LIST_Y) / ROW_HEIGHT;
        if (row < 0 || row >= VISIBLE_ROWS) {
            return ItemStack.EMPTY;
        }
        if (menu.rarity() == 4 && relativeX >= TARGET_BUTTON_X && relativeX < TARGET_BUTTON_X + TARGET_BUTTON_WIDTH) {
            return ItemStack.EMPTY;
        }
        int index = scroll + row;
        if (index < 0 || index >= menu.rewards().size()) {
            return ItemStack.EMPTY;
        }
        return menu.rewards().get(index).createStack(menu.rewards().get(index).count());
    }

    private int maxScroll() {
        return Math.max(0, menu.rewards().size() - VISIBLE_ROWS);
    }

    private int scrollThumbHeight() {
        int total = menu.rewards().size();
        if (total <= VISIBLE_ROWS) {
            return SCROLLBAR_HEIGHT;
        }
        return Math.max(16, SCROLLBAR_HEIGHT * VISIBLE_ROWS / total);
    }

    private int scrollThumbY() {
        int maxScroll = maxScroll();
        if (maxScroll <= 0) {
            return SCROLLBAR_Y;
        }
        int track = SCROLLBAR_HEIGHT - scrollThumbHeight();
        return SCROLLBAR_Y + track * scroll / maxScroll;
    }

    private ChatFormatting rarityColor(int rarity) {
        return switch (Math.max(1, Math.min(4, rarity))) {
            case 4 -> ChatFormatting.GOLD;
            case 3 -> ChatFormatting.LIGHT_PURPLE;
            case 2 -> ChatFormatting.AQUA;
            default -> ChatFormatting.GREEN;
        };
    }

    private MutableComponent rarityName(int rarity) {
        return Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha_rarity_" + Math.max(1, Math.min(4, rarity)));
    }

    private String trimToWidth(Component text, int width) {
        return font.plainSubstrByWidth(text.getString(), width);
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
