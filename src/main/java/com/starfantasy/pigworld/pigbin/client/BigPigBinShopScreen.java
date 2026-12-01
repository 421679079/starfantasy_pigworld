package com.starfantasy.pigworld.pigbin.client;

import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
import com.starfantasy.pigworld.pigbin.config.SyncedPigBinConfig;
import com.starfantasy.pigworld.pigbin.menu.BigPigBinShopMenu;
import com.starfantasy.pigworld.pigbin.network.OpenBigPigBinPacket;
import com.starfantasy.pigworld.pigbin.network.PigBinNetwork;
import com.starfantasy.pigworld.pigbin.network.ShopBuyPacket;
import com.starfantasy.pigworld.pigbin.shop.ShopEntry;
import com.starfantasy.pigworld.pigbin.shop.ShopSearch;
import com.starfantasy.pigworld.pigbin.shop.ShopTab;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public final class BigPigBinShopScreen extends AbstractContainerScreen<BigPigBinShopMenu> {
    private static final int X = 102, Y = 49, ROW = 29, ROWS = 5, VIEW = ROW * ROWS;
    private static final int BUY_X = 264, SCROLL_X = 306;
    private final List<ShopButton> buyButtons = new ArrayList<>();
    private List<ShopSearch.Result> results = List.of();
    private String tabId = "";
    private String query = "";
    private boolean globalSearch = PigBinClientConfig.globalSearch();
    private int scroll;
    private long revision;
    private ShopSearch.Result selected;
    private EditBox searchBox;
    private EditBox quantityBox;
    private ShopButton confirmButton;
    private String quantityText = "1";
    private boolean dragging;
    private int dragOffset;

    public BigPigBinShopScreen(BigPigBinShopMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 316;
        imageHeight = 232;
        inventoryLabelY = 1000;
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("screen.starfantasy_pigworld.big_pig_bin." + key, args);
    }

    @Override
    public void removed() {
        PigBinClientConfig.saveSearchScope(globalSearch);
        super.removed();
    }

    @Override
    protected void init() {
        super.init();
        if (revision != SyncedPigBinConfig.shopRevision()) selected = null;
        revision = SyncedPigBinConfig.shopRevision();
        refreshResults();
        rebuildShopWidgets();
    }

    private void refreshResults() {
        List<ShopTab> tabs = SyncedPigBinConfig.shopTabs();
        if (tabs.stream().noneMatch(tab -> tab.id().equals(tabId))) tabId = tabs.isEmpty() ? "" : tabs.get(0).id();
        results = ShopSearch.find(tabs, tabId, globalSearch, query, minecraft.player);
        scroll = Math.max(0, Math.min(scroll, maxScroll()));
    }

    private void rebuildShopWidgets() {
        clearWidgets();
        buyButtons.clear();
        searchBox = null;
        quantityBox = null;
        confirmButton = null;
        if (selected != null) {
            buildConfirm();
            return;
        }
        List<ShopTab> tabs = SyncedPigBinConfig.shopTabs();
        for (int i = 0; i < tabs.size(); i++) {
            ShopTab tab = tabs.get(i);
            ItemStack icon = tab.entries().isEmpty() ? ItemStack.EMPTY : tab.entries().get(0).displayStack();
            ShopButton button = new ShopButton(leftPos + 8, topPos + 50 + i * 21, 86, 19, tab.label(), b -> {
                tabId = tab.id();
                scroll = 0;
                refreshResults();
                rebuildShopWidgets();
            }).selected(tab.id().equals(tabId)).icon(icon);
            button.setTooltip(Tooltip.create(tab.label().copy().append(" · " + tab.entries().size())));
            addRenderableWidget(button);
        }
        addRenderableWidget(new ShopButton(leftPos + 8, topPos + 202, 86, 20, tr("back"), b ->
                PigBinNetwork.channel.sendToServer(new OpenBigPigBinPacket(menu.pos()))));

        searchBox = new EditBox(font, leftPos + 119, topPos + 208, 103, 12, tr("shop_search"));
        searchBox.setBordered(false);
        searchBox.setMaxLength(128);
        searchBox.setTextColor(ShopButton.TEXT);
        searchBox.setValue(query);
        searchBox.setResponder(value -> {
            query = value;
            scroll = 0;
            refreshResults();
            rebuildBuyButtons();
        });
        addRenderableWidget(searchBox);
        addRenderableWidget(new ShopButton(leftPos + 228, topPos + 202, 34, 20, tr("shop_search_clear"), b -> searchBox.setValue("")));
        ShopButton scope = new ShopButton(leftPos + 264, topPos + 202, 42, 20, tr(globalSearch ? "shop_scope_all" : "shop_scope_tab"), b -> {
            globalSearch = !globalSearch;
            scroll = 0;
            refreshResults();
            rebuildShopWidgets();
            setFocused(searchBox);
        });
        scope.selected(globalSearch);
        scope.setTooltip(Tooltip.create(tr(globalSearch ? "shop_scope_all_help" : "shop_scope_tab_help")));
        addRenderableWidget(scope);
        rebuildBuyButtons();
    }

    private void rebuildBuyButtons() {
        buyButtons.forEach(this::removeWidget);
        buyButtons.clear();
        for (int i = 0; i < visibleRows(); i++) {
            ShopSearch.Result result = results.get(scroll + i);
            ShopButton button = new ShopButton(leftPos + BUY_X, topPos + Y + i * ROW + 5, 36, 19, tr("buy"), b -> {
                selected = result;
                quantityText = "1";
                dragging = false;
                rebuildShopWidgets();
            });
            button.active = !result.entry().displayStack().isEmpty();
            buyButtons.add(addRenderableWidget(button));
        }
    }

    private void buildConfirm() {
        quantityText = Integer.toString(Math.min(parseQuantity(), maxAffordable()));
        quantityBox = new EditBox(font, leftPos + 158, topPos + 139, 76, 12, tr("shop_quantity"));
        quantityBox.setBordered(false);
        quantityBox.setTextColor(ShopButton.TEXT);
        quantityBox.setMaxLength(3);
        quantityBox.setFilter(value -> value.matches("\\d{0,3}"));
        quantityBox.setValue(quantityText);
        quantityBox.setResponder(value -> {
            quantityText = value;
            updateConfirmButton();
        });
        addRenderableWidget(quantityBox);
        confirmButton = addRenderableWidget(new ShopButton(leftPos + 80, topPos + 167, 156, 22, tr("shop_confirm"), b -> buySelected()));
        updateConfirmButton();
        addRenderableWidget(new ShopButton(leftPos + 110, topPos + 202, 96, 20, tr("back"), b -> {
            selected = null;
            rebuildShopWidgets();
        }));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (revision != SyncedPigBinConfig.shopRevision()) {
            revision = SyncedPigBinConfig.shopRevision();
            selected = null;
            dragging = false;
            refreshResults();
            rebuildShopWidgets();
        }
        if (searchBox != null) searchBox.tick();
        if (quantityBox != null) quantityBox.tick();
        updateConfirmButton();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        ItemStack hovered = hoveredStack(mouseX - leftPos, mouseY - topPos);
        if (!hovered.isEmpty()) g.renderTooltip(font, hovered, mouseX, mouseY);
        if (selected == null && mouseX >= leftPos + X && mouseX < leftPos + 224 && mouseY >= topPos + 202 && mouseY < topPos + 222) {
            g.renderComponentTooltip(font, tr("shop_search_help").getString().lines().map(line -> (Component) Component.literal(line)).toList(), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        PigBinTheme.shell(g, x, y, imageWidth, imageHeight);
        if (selected == null) {
            ShopButton.frame(g, x + 6, y + 33, 90, 164, 0xFF6A5360, 0xFF40343D, 0xFF382F36);
            for (int i = 0; i < visibleRows(); i++) {
                int rowY = y + Y + i * ROW;
                boolean hover = mouseX >= x + X && mouseX < x + 302 && mouseY >= rowY && mouseY < rowY + ROW - 2;
                ShopButton.frame(g, x + X, rowY, 200, ROW - 2, hover ? 0xFFC995B0 : 0xFF79616F,
                        hover ? 0xFF6A5360 : 0xFF584651, 0xFF4C3D47);
                g.fill(x + X + 1, rowY + 5, x + X + 2, rowY + ROW - 7, 0xFFC995B0);
            }
            ShopButton.frame(g, x + X, y + 202, 122, 20, searchBox != null && searchBox.isFocused() ? ShopButton.GOLD : 0xFF927684, 0xFF30272E, 0xFF3D3039);
            if (query.isEmpty()) g.drawString(font, tr("shop_search_hint"), x + 119, y + 208, 0xFFA99AA3, false);
            g.fill(x + 108, y + 208, x + 114, y + 214, ShopButton.MUTED);
            g.fill(x + 109, y + 209, x + 113, y + 213, 0xFF352B33);
            g.fill(x + 113, y + 213, x + 116, y + 216, ShopButton.MUTED);
        } else {
            ShopButton.frame(g, x + 38, y + 52, 240, 106, 0xFF806674, 0xFF584651, 0xFF453741);
            g.fill(x + 53, y + 103, x + 263, y + 104, 0xFF806674);
            ShopButton.frame(g, x + 152, y + 133, 88, 20, quantityBox != null && quantityBox.isFocused() ? ShopButton.GOLD : 0xFF927684,
                    0xFF30272E, 0xFF3D3039);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 38, 13, ShopButton.TEXT, false);
        String balance = tr("balance", PigBinConfig.formatMoney(menu.balanceUnits())).getString();
        g.drawString(font, balance, 304 - font.width(balance), 13, ShopButton.GOLD, false);
        if (selected != null) {
            renderConfirm(g);
            return;
        }
        g.drawString(font, tr("shop_categories"), 13, 38, ShopButton.MUTED, false);
        String name = globalSearch && !query.isBlank() ? tr("shop_scope_all").getString() : SyncedPigBinConfig.shopTabs().stream()
                .filter(tab -> tab.id().equals(tabId)).map(tab -> tab.label().getString()).findFirst().orElse("");
        g.drawString(font, font.plainSubstrByWidth(name, 120), X, 36, ShopButton.TEXT, false);
        String count = tr("shop_results", results.size()).getString();
        g.drawString(font, count, 301 - font.width(count), 36, ShopButton.MUTED, false);
        if (results.isEmpty()) {
            g.drawCenteredString(font, tr(query.isBlank() ? "shop_empty" : "shop_no_results"), 202, 108, ShopButton.TEXT);
            g.drawCenteredString(font, tr("shop_search_tip"), 202, 125, ShopButton.MUTED);
        }
        for (int i = 0; i < visibleRows(); i++) {
            ShopSearch.Result result = results.get(scroll + i);
            int rowY = Y + i * ROW;
            ItemStack stack = result.entry().displayStack();
            ShopButton.frame(g, X + 5, rowY + 4, 20, 20, 0xFF927684, 0xFF382D35, 0xFF4A3B45);
            g.renderItem(stack, X + 7, rowY + 6);
            g.renderItemDecorations(font, stack, X + 7, rowY + 6);
            g.drawString(font, font.plainSubstrByWidth(stack.getHoverName().getString(), BUY_X - X - 36), X + 31, rowY + 4, ShopButton.TEXT, false);
            g.drawString(font, priceText(result.entry()), X + 31, rowY + 16, ShopButton.GOLD, false);
        }
        g.fill(SCROLL_X, Y, SCROLL_X + 4, Y + VIEW - 2, 0xFF3B3039);
        if (maxScroll() > 0) {
            g.fill(SCROLL_X, thumbY(), SCROLL_X + 4, thumbY() + thumbHeight(), 0xFFC995B0);
            g.fill(SCROLL_X + 1, thumbY() + 1, SCROLL_X + 3, thumbY() + thumbHeight() - 1, 0xFFE6B8CE);
        }
    }

    private void renderConfirm(GuiGraphics g) {
        g.drawCenteredString(font, tr("shop_order"), imageWidth / 2, 37, ShopButton.GOLD);
        ItemStack stack = selected.entry().displayStack();
        ShopButton.frame(g, 54, 65, 28, 28, 0xFFC995B0, 0xFF382D35, 0xFF4A3B45);
        g.renderItem(stack, 60, 71);
        g.renderItemDecorations(font, stack, 60, 71);
        g.drawString(font, font.plainSubstrByWidth(stack.getHoverName().getString(), 170), 92, 66, ShopButton.TEXT, false);
        g.drawString(font, priceText(selected.entry()), 92, 81, ShopButton.GOLD, false);
        g.drawString(font, tr("shop_total", PigBinConfig.formatMoney(totalCost())), 54, 113, ShopButton.GOLD, false);
        g.drawString(font, tr("shop_quantity"), 54, 139, ShopButton.MUTED, false);
        g.drawCenteredString(font, Component.literal(selected.tabName()), imageWidth / 2, 191, ShopButton.MUTED);
    }

    private Component priceText(ShopEntry entry) {
        return entry.unitCount() <= 1 ? tr("shop_price_one", PigBinConfig.formatMoney(entry.priceUnits()))
                : tr("shop_price_many", PigBinConfig.formatMoney(entry.priceUnits()), entry.unitCount());
    }

    private int parseQuantity() {
        try { return Math.max(0, Math.min(999, Integer.parseInt(quantityText))); }
        catch (NumberFormatException ignored) { return 0; }
    }

    private long totalCost() {
        if (selected == null) return 0L;
        try { return Math.multiplyExact(selected.entry().priceUnits(), parseQuantity()); }
        catch (ArithmeticException ignored) { return Long.MAX_VALUE; }
    }

    private int maxAffordable() {
        if (selected == null || selected.entry().priceUnits() <= 0) return 0;
        return (int) Math.min(999L, menu.balanceUnits() / selected.entry().priceUnits());
    }

    private void updateConfirmButton() {
        if (confirmButton != null) confirmButton.active = parseQuantity() > 0 && parseQuantity() <= maxAffordable();
    }

    private void buySelected() {
        if (selected == null || parseQuantity() <= 0 || parseQuantity() > maxAffordable()) return;
        if (revision != SyncedPigBinConfig.shopRevision()) return;
        int quantity = parseQuantity();
        long remaining = menu.balanceUnits() - totalCost();
        PigBinNetwork.channel.sendToServer(new ShopBuyPacket(menu.pos(), selected.tabId(), selected.entryIndex(), quantity, revision));
        quantityBox.setValue(Integer.toString((int) Math.min(quantity, remaining / selected.entry().priceUnits())));
    }

    private ItemStack hoveredStack(int x, int y) {
        if (selected != null) return x >= 54 && x < 264 && y >= 65 && y < 97 ? selected.entry().displayStack() : ItemStack.EMPTY;
        if (x < X || x >= BUY_X || y < Y || y >= Y + VIEW || (y - Y) % ROW >= ROW - 2) return ItemStack.EMPTY;
        int index = scroll + (y - Y) / ROW;
        return index < results.size() ? results.get(index).entry().displayStack() : ItemStack.EMPTY;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE && selected != null) {
            selected = null;
            rebuildShopWidgets();
            return true;
        }
        // The focused field consumes inventory hotkeys as text input.
        EditBox editing = selected == null ? searchBox : quantityBox;
        if (editing != null && editing.isFocused() && key != GLFW.GLFW_KEY_ESCAPE) {
            if (key == GLFW.GLFW_KEY_ENTER && selected != null) buySelected();
            else if (key == GLFW.GLFW_KEY_TAB) return super.keyPressed(key, scanCode, modifiers);
            else editing.keyPressed(key, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (selected == null && button == 0 && maxScroll() > 0 && mouseX >= leftPos + SCROLL_X - 2 && mouseX < leftPos + SCROLL_X + 6 && mouseY >= topPos + Y && mouseY < topPos + Y + VIEW) {
            int y = (int) mouseY - topPos;
            dragOffset = y >= thumbY() && y < thumbY() + thumbHeight() ? y - thumbY() : thumbHeight() / 2;
            dragging = true;
            dragTo(y);
            return true;
        }
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        // The event dispatcher focuses the clicked (now replaced) scope button after its callback.
        if (selected == null && button == 0 && mouseX >= leftPos + 228 && mouseX < leftPos + 306
                && mouseY >= topPos + 202 && mouseY < topPos + 222) setFocused(searchBox);
        return handled;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        if (selected == null && x >= leftPos + X && x < leftPos + 312 && y >= topPos + Y && y < topPos + Y + VIEW) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll + (delta > 0 ? -1 : 1)));
            rebuildBuyButtons();
            return true;
        }
        return super.mouseScrolled(x, y, delta);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (dragging && button == 0) { dragTo((int) y - topPos); return true; }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button == 0 && dragging) { dragging = false; return true; }
        return super.mouseReleased(x, y, button);
    }

    private void dragTo(int y) {
        int travel = VIEW - 2 - thumbHeight();
        if (travel > 0) scroll = Math.max(0, Math.min(maxScroll(), Math.round((y - Y - dragOffset) * (float) maxScroll() / travel)));
        rebuildBuyButtons();
    }

    private int maxScroll() { return Math.max(0, results.size() - ROWS); }
    private int visibleRows() { return Math.min(ROWS, results.size() - scroll); }
    private int thumbHeight() { return Math.max(16, (VIEW - 2) * ROWS / Math.max(ROWS, results.size())); }
    private int thumbY() { return Y + (maxScroll() == 0 ? 0 : scroll * (VIEW - 2 - thumbHeight()) / maxScroll()); }
}
