package com.starfantasy.pigworld.pigbin.client;

import com.starfantasy.pigworld.pigbin.PigBinModule;
import com.starfantasy.pigworld.pigbin.block.BigPigBinBlockEntity;
import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
import com.starfantasy.pigworld.pigbin.config.SyncedPigBinConfig;
import com.starfantasy.pigworld.pigbin.data.ReceiptHistory;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinMenu;
import com.starfantasy.pigworld.pigbin.network.BankActionPacket;
import com.starfantasy.pigworld.pigbin.network.OpenGachaPacket;
import com.starfantasy.pigworld.pigbin.network.OpenShopPacket;
import com.starfantasy.pigworld.pigbin.network.PigBinNetwork;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public final class BigPigBinScreen extends AbstractContainerScreen<BigPigBinMenu> {
    private static final int RIGHT_PANEL_X = 176;
    private static final int RIGHT_PANEL_WIDTH = 132;
    private static final int RECEIPT_Y = 40;
    private static final int RECEIPT_VIEW_HEIGHT = 136;
    private static final int RECEIPT_LINE_HEIGHT = 10;
    private static final int SLOT_X = 7;
    private static final int BIN_SLOT_Y = 39;
    private static final int INVENTORY_SLOT_Y = 125;
    private static final int HOTBAR_SLOT_Y = 183;

    private Mode mode = Mode.MAIN;
    private String withdrawText = "1";
    private EditBox withdrawBox;
    private boolean updatingWithdrawBox;
    private int receiptScroll;
    private Map<ResourceLocation, Integer> inflationPercents = Map.of();

    public BigPigBinScreen(BigPigBinMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 316;
        imageHeight = 232;
        titleLabelY = 13;
        titleLabelX = 38;
        inventoryLabelY = 110;
    }

    @Override
    protected void init() {
        super.init();
        setInflationPercents(PigBinClientPacketHandler.consumeInflation(menu.pos()));
        rebuildButtons();
    }

    public boolean isFor(BlockPos pos) {
        return menu.pos().equals(pos);
    }

    public void setInflationPercents(Map<ResourceLocation, Integer> percents) {
        inflationPercents = Map.copyOf(new LinkedHashMap<>(percents));
    }

    private void rebuildButtons() {
        clearWidgets();
        withdrawBox = null;
        int panelX = leftPos + RIGHT_PANEL_X;
        int y = topPos + 40;
        if (mode == Mode.MAIN) {
            addRenderableWidget(new TexturedButton(panelX, y, RIGHT_PANEL_WIDTH, 20, Component.translatable("screen.starfantasy_pigworld.big_pig_bin.deposit"), button ->
                    PigBinNetwork.channel.sendToServer(new BankActionPacket(menu.pos(), BankActionPacket.DEPOSIT_ALL, 0))));
            withdrawBox = new EditBox(font, panelX + 6, y + 47, RIGHT_PANEL_WIDTH - 12, 12, Component.empty());
            withdrawBox.setBordered(false);
            withdrawBox.setTextColor(ShopButton.TEXT);
            withdrawBox.setFilter(value -> value.matches("\\d{0,8}"));
            withdrawBox.setValue(withdrawText);
            withdrawBox.setResponder(this::setWithdrawTextFromInput);
            addRenderableWidget(withdrawBox);
            addRenderableWidget(new TexturedButton(panelX, y + 64, RIGHT_PANEL_WIDTH, 20, Component.translatable("screen.starfantasy_pigworld.big_pig_bin.withdraw"), button -> withdrawFromInput()));
            addRenderableWidget(new TexturedButton(panelX, y + 98, RIGHT_PANEL_WIDTH, 20, Component.translatable("screen.starfantasy_pigworld.big_pig_bin.receipts"), button -> {
                mode = Mode.RECEIPT;
                receiptScroll = 0;
                rebuildButtons();
            }));
            addRenderableWidget(new TexturedButton(panelX, y + 122, RIGHT_PANEL_WIDTH, 20, Component.translatable("screen.starfantasy_pigworld.big_pig_bin.shop"), button ->
                    PigBinNetwork.channel.sendToServer(new OpenShopPacket(menu.pos()))));
            addRenderableWidget(new TexturedButton(panelX, y + 146, RIGHT_PANEL_WIDTH, 20, Component.translatable("screen.starfantasy_pigworld.big_pig_bin.gacha"), button ->
                    PigBinNetwork.channel.sendToServer(new OpenGachaPacket(menu.pos()))));
        } else if (mode == Mode.RECEIPT) {
            addRenderableWidget(new TexturedButton(panelX, y + 144, RIGHT_PANEL_WIDTH, 20, Component.translatable("screen.starfantasy_pigworld.big_pig_bin.back"), button -> {
                mode = Mode.MAIN;
                rebuildButtons();
            }));
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        drawLockedSellSlots(guiGraphics);
        renderMergedTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        PigBinTheme.shell(guiGraphics, leftPos, topPos, imageWidth, imageHeight);
        PigBinTheme.panel(guiGraphics, leftPos + 4, topPos + 35, 166, 64);
        PigBinTheme.panel(guiGraphics, leftPos + 4, topPos + 121, 166, 82);
        if (mode == Mode.MAIN) PigBinTheme.panel(guiGraphics, leftPos + RIGHT_PANEL_X, topPos + 82, RIGHT_PANEL_WIDTH, 20);
        else PigBinTheme.panel(guiGraphics, leftPos + RIGHT_PANEL_X - 2, topPos + RECEIPT_Y - 3, RIGHT_PANEL_WIDTH + 4, RECEIPT_VIEW_HEIGHT + 6);
        drawSlotGrid(guiGraphics, leftPos + SLOT_X, topPos + BIN_SLOT_Y, 9, 3);
        drawSlotGrid(guiGraphics, leftPos + SLOT_X, topPos + INVENTORY_SLOT_Y, 9, 3);
        drawSlotGrid(guiGraphics, leftPos + SLOT_X, topPos + HOTBAR_SLOT_Y, 9, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, title, titleLabelX, titleLabelY, ShopButton.TEXT, false);
        guiGraphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, ShopButton.TEXT, false);
        int x = RIGHT_PANEL_X;
        guiGraphics.drawString(font, Component.translatable("screen.starfantasy_pigworld.big_pig_bin.balance", PigBinConfig.formatMoney(menu.balanceUnits())), 210, 13, ShopButton.GOLD, false);
        if (mode == Mode.MAIN) {
            guiGraphics.drawString(font, trimToPanel(Component.translatable("screen.starfantasy_pigworld.big_pig_bin.exchange", SyncedPigBinConfig.unitsPerCoin())), x, 71, ShopButton.MUTED, false);
        } else if (mode == Mode.RECEIPT) {
            renderReceipt(guiGraphics, x, RECEIPT_Y);
        }
    }

    private void renderReceipt(GuiGraphics guiGraphics, int x, int y) {
        int maxScroll = maxReceiptScroll();
        receiptScroll = clamp(receiptScroll, 0, maxScroll);
        guiGraphics.enableScissor(leftPos + x, topPos + y, leftPos + x + RIGHT_PANEL_WIDTH, topPos + y + RECEIPT_VIEW_HEIGHT);
        renderReceiptContents(guiGraphics, x, y - receiptScroll, maxScroll > 0);
        guiGraphics.disableScissor();
        if (maxScroll > 0) {
            renderReceiptScrollBar(guiGraphics, x, y, maxScroll);
        }
    }

    private void renderReceiptContents(GuiGraphics guiGraphics, int x, int y, boolean hasScrollBar) {
        ReceiptHistory receiptHistory = menu.receiptHistory();
        if (receiptHistory.isEmpty()) {
            guiGraphics.drawString(font, Component.translatable("screen.starfantasy_pigworld.big_pig_bin.no_receipts"), x, y, ShopButton.MUTED, false);
            return;
        }

        int textWidth = hasScrollBar ? RIGHT_PANEL_WIDTH - 8 : RIGHT_PANEL_WIDTH;
        int lineY = y;
        for (ReceiptHistory.Entry entry : receiptHistory.entries()) {
            Component dayText = Component.translatable("screen.starfantasy_pigworld.big_pig_bin.receipt_day", entry.day() + 1L);
            Component profitText = Component.translatable("screen.starfantasy_pigworld.big_pig_bin.receipt_profit", PigBinConfig.formatMoney(entry.profitUnits()));
            String day = trimToWidth(dayText, textWidth);
            int profitX = x + font.width(day) + 4;
            int remainingWidth = Math.max(0, textWidth - font.width(day) - 4);
            guiGraphics.drawString(font, day, x, lineY, ShopButton.MUTED, false);
            if (remainingWidth > 0) {
                String profit = trimToWidth(profitText, remainingWidth);
                guiGraphics.drawString(font, profit, profitX, lineY, ShopButton.GOLD, false);
            }
            lineY += RECEIPT_LINE_HEIGHT;
        }
    }

    private void renderReceiptScrollBar(GuiGraphics guiGraphics, int x, int y, int maxScroll) {
        int trackX = x + RIGHT_PANEL_WIDTH - 3;
        int contentHeight = receiptContentHeight();
        int thumbHeight = Math.max(12, RECEIPT_VIEW_HEIGHT * RECEIPT_VIEW_HEIGHT / Math.max(RECEIPT_VIEW_HEIGHT, contentHeight));
        int thumbTravel = RECEIPT_VIEW_HEIGHT - thumbHeight;
        int thumbY = y + receiptScroll * thumbTravel / maxScroll;
        guiGraphics.fill(trackX, y, trackX + 4, y + RECEIPT_VIEW_HEIGHT, 0xFF332A31);
        guiGraphics.fill(trackX + 1, thumbY, trackX + 3, thumbY + thumbHeight, ShopButton.GOLD);
    }

    private void withdrawFromInput() {
        int requested = parsePositiveInt(withdrawText);
        int available = maxWithdrawableCoins();
        int withdrawn = Math.max(0, Math.min(requested, available));
        int remainingAvailable = Math.max(0, available - withdrawn);
        withdrawText = Integer.toString(Math.max(0, Math.min(requested, remainingAvailable)));
        if (withdrawBox != null) {
            withdrawBox.setValue(withdrawText);
        }
        if (withdrawn <= 0) {
            return;
        }
        PigBinNetwork.channel.sendToServer(new BankActionPacket(menu.pos(), BankActionPacket.WITHDRAW, withdrawn));
    }

    private void setWithdrawTextFromInput(String value) {
        if (updatingWithdrawBox) {
            withdrawText = value;
            return;
        }

        String limited = limitInputToMax(value, maxWithdrawableCoins());
        withdrawText = limited;
        if (!limited.equals(value) && withdrawBox != null) {
            updatingWithdrawBox = true;
            withdrawBox.setValue(limited);
            updatingWithdrawBox = false;
        }
    }

    private int maxWithdrawableCoins() {
        return (int) Math.min(PigBinModule.MAX_WITHDRAW_COINS_PER_ACTION, menu.balanceUnits() / SyncedPigBinConfig.unitsPerCoin());
    }

    private String limitInputToMax(String value, int maxValue) {
        if (value == null || value.isBlank()) {
            return "";
        }
        try {
            long requested = Long.parseLong(value);
            if (requested > maxValue) {
                return Integer.toString(Math.max(0, maxValue));
            }
            return value;
        } catch (NumberFormatException ignored) {
            return Integer.toString(Math.max(0, maxValue));
        }
    }

    private int parsePositiveInt(String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        try {
            return Math.max(0, Integer.parseInt(text));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private int maxReceiptScroll() {
        return Math.max(0, receiptContentHeight() - RECEIPT_VIEW_HEIGHT);
    }

    private int receiptContentHeight() {
        ReceiptHistory receiptHistory = menu.receiptHistory();
        if (receiptHistory.isEmpty()) {
            return RECEIPT_LINE_HEIGHT;
        }
        return receiptHistory.entries().size() * RECEIPT_LINE_HEIGHT;
    }

    private String trimToPanel(Component text) {
        return trimToWidth(text, RIGHT_PANEL_WIDTH);
    }

    private String trimToWidth(Component text, int width) {
        return font.plainSubstrByWidth(text.getString(), width);
    }

    private void drawSlotGrid(GuiGraphics guiGraphics, int x, int y, int columns, int rows) {
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                PigBinTheme.slot(guiGraphics, x + col * 18 - 1, y + row * 18 - 1);
            }
        }
    }

    private void drawLockedSellSlots(GuiGraphics guiGraphics) {
        int unlockedSlots = menu.unlockedSellSlots();
        for (int slot = unlockedSlots; slot < BigPigBinBlockEntity.SLOT_COUNT; slot++) {
            int col = slot % 9;
            int row = slot / 9;
            int x = leftPos + SLOT_X + col * 18 - 1;
            int y = topPos + BIN_SLOT_Y + row * 18 - 1;
            guiGraphics.fill(x, y, x + 18, y + 18, 0xAA1E1820);
            drawLockIcon(guiGraphics, x, y);
        }
    }

    private void drawLockIcon(GuiGraphics guiGraphics, int x, int y) {
        int color = 0xFFC7B3C0;
        int shadow = 0xFF3A2F38;
        guiGraphics.fill(x + 6, y + 5, x + 12, y + 7, color);
        guiGraphics.fill(x + 5, y + 7, x + 7, y + 10, color);
        guiGraphics.fill(x + 11, y + 7, x + 13, y + 10, color);
        guiGraphics.fill(x + 4, y + 10, x + 14, y + 15, color);
        guiGraphics.fill(x + 7, y + 12, x + 11, y + 14, shadow);
    }

    private void renderMergedTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        int slot = hoveredBinSlot(mouseX, mouseY);
        if (slot >= 0 && slot < menu.unlockedSellSlots()) {
            Slot menuSlot = menu.getSlot(slot);
            ItemStack stack = menuSlot.getItem();
            if (!stack.isEmpty()) {
                List<Component> tooltip = new ArrayList<>(getTooltipFromContainerItem(stack));
                inflationTooltip(stack, tooltip);
                guiGraphics.renderTooltip(font, tooltip, stack.getTooltipImage(), stack, mouseX, mouseY);
                return;
            }
            renderTooltip(guiGraphics, mouseX, mouseY);
            return;
        }

        if (slot < 0) {
            renderTooltip(guiGraphics, mouseX, mouseY);
            return;
        }

        Slot menuSlot = menu.getSlot(slot);
        ItemStack stack = menuSlot.getItem();
        if (stack.isEmpty()) {
            guiGraphics.renderTooltip(font, List.of(
                    Component.translatable("tooltip.starfantasy_pigworld.big_pig_bin.locked_slot_empty_1").withStyle(ChatFormatting.GRAY),
                    Component.translatable("tooltip.starfantasy_pigworld.big_pig_bin.locked_slot_empty_2").withStyle(ChatFormatting.GRAY)
            ), java.util.Optional.empty(), mouseX, mouseY);
            return;
        }

        List<Component> tooltip = new ArrayList<>();
        tooltip.add(Component.translatable("tooltip.starfantasy_pigworld.big_pig_bin.locked_slot").withStyle(ChatFormatting.GRAY));
        tooltip.addAll(getTooltipFromContainerItem(stack));
        guiGraphics.renderTooltip(font, tooltip, stack.getTooltipImage(), stack, mouseX, mouseY);
    }

    private void inflationTooltip(ItemStack stack, List<Component> tooltip) {
        if (!SyncedPigBinConfig.inflationActive()) {
            return;
        }
        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (itemId == null) {
            return;
        }
        int percent = Math.max(0, Math.min(100, inflationPercents.getOrDefault(itemId, 100)));
        if (percent >= 100) {
            return;
        }
        tooltip.add(Component.translatable("tooltip.starfantasy_pigworld.big_pig_bin.inflation", percent).withStyle(ChatFormatting.RED));
    }

    private int hoveredBinSlot(double mouseX, double mouseY) {
        for (int slot = 0; slot < BigPigBinBlockEntity.SLOT_COUNT; slot++) {
            int col = slot % 9;
            int row = slot / 9;
            int x = leftPos + SLOT_X + col * 18 - 1;
            int y = topPos + BIN_SLOT_Y + row * 18 - 1;
            if (mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18) {
                return slot;
            }
        }
        return -1;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mode == Mode.RECEIPT && isMouseOverReceipt(mouseX, mouseY)) {
            int maxScroll = maxReceiptScroll();
            if (maxScroll > 0) {
                int direction = delta > 0.0D ? -1 : 1;
                receiptScroll = clamp(receiptScroll + direction * RECEIPT_LINE_HEIGHT, 0, maxScroll);
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private boolean isMouseOverReceipt(double mouseX, double mouseY) {
        return mouseX >= leftPos + RIGHT_PANEL_X
                && mouseX < leftPos + RIGHT_PANEL_X + RIGHT_PANEL_WIDTH
                && mouseY >= topPos + RECEIPT_Y
                && mouseY < topPos + RECEIPT_Y + RECEIPT_VIEW_HEIGHT;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private enum Mode {
        MAIN,
        RECEIPT
    }
}
