package com.starfantasy.pigworld.client;

import com.starfantasy.pigworld.PigWorldSounds;
import com.starfantasy.pigworld.pigbin.registry.PigBinRegistry;
import com.starfantasy.pigworld.table.GameTableMenu;
import com.starfantasy.pigworld.table.TableCards;
import com.starfantasy.pigworld.table.TableGame;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

abstract class GameTableScreen<M extends GameTableMenu> extends Screen implements MenuAccess<M> {
    private static final int W = 390, H = 228;
    private static final int SIDEBAR_X = 257, SIDEBAR_W = 128;
    protected static final int INK = 0xff533c43, CREAM = 0xfffff4d9, MINT = 0xffb4e4ce, ROSE = 0xffffcfca;
    private static final String[] STAR = {
            "     #     ", "    ###    ", "    ###    ", "###########", " ######### ",
            "  #######  ", "  #######  ", "  #######  ", " ###   ### ", " ##     ## "};
    private enum Dialog { NONE, RESET, EXIT, SETTLE }
    private Dialog dialog = Dialog.NONE;
    private int displayedPhase = -1;
    private long victoryShownAt = -1;
    private boolean victoryVisible;
    protected final M menu;
    private final TableGame game;
    private GameTableTip tip;
    private final ItemStack pigCoin = new ItemStack(PigBinRegistry.MONEY.get());
    private final Map<Item, ItemStack> icons = new IdentityHashMap<>();
    private float scale;
    private int ox, oy;

    GameTableScreen(M menu, Component title, TableGame game) {
        super(title);
        this.menu = menu;
        this.game = game;
        menu.onWin(stars -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, GameTableMenu.resultButton(stars)));
    }

    @Override public M getMenu() { return menu; }
    @Override public boolean isPauseScreen() { return false; }

    @Override public void removed() {
        if (minecraft.player != null) menu.removed(minecraft.player);
        super.removed();
    }

    protected static Component text(String key, Object... args) {
        return Component.translatable("screen.starfantasy_pigworld.link." + key, args);
    }

    @Override protected void init() {
        super.init();
        float fit = Math.min((float)width / (W + 8), (float)height / (H + 8));
        scale = Math.min(fit, Math.max(fit * .75f, (float)(2.1 / minecraft.getWindow().getGuiScale())));
        ox = Math.round((width - W * scale) / 2);
        oy = Math.round((height - H * scale) / 2);
        tip = new GameTableTip(game, font, SIDEBAR_W - 2);
        controls();
    }

    private void controls() {
        clearWidgets();
        displayedPhase = menu.phase();
        if (dialog != Dialog.NONE) {
            button(W / 2 - 76, 128, 70, text("cancel"), CREAM, () -> modal(Dialog.NONE));
            button(W / 2 + 6, 128, 70, text(dialog == Dialog.SETTLE ? "settle" : dialog == Dialog.EXIT ? "exit" : "reset"), dialog == Dialog.SETTLE ? 0xffffd570 : ROSE, () -> {
                if (dialog == Dialog.EXIT) leave();
                else if (dialog == Dialog.SETTLE) {
                    settleRound();
                    modal(Dialog.NONE);
                } else {
                    resetEffects();
                    send(GameTableMenu.RESTART);
                    modal(Dialog.NONE);
                }
            });
        } else if (displayedPhase == GameTableMenu.INTRO) {
            button(W / 2 - 79, 156, 66, text("cancel"), CREAM, this::leave);
            button(W / 2 - 3, 156, 82, text("start"), MINT, () -> send(GameTableMenu.START));
        } else {
            button(SIDEBAR_X, 104, 61, text("reset"), MINT, () -> modal(Dialog.RESET));
            button(SIDEBAR_X + 67, 104, 61, text("exit"), ROSE, () -> modal(Dialog.EXIT));
            if (displayedPhase == GameTableMenu.PLAYING) addPlayButtons();
            if (displayedPhase == GameTableMenu.WON) {
                for (var widget : children()) if (widget instanceof Button b) b.active = false;
            }
        }
    }

    protected void addPlayButtons() {}

    protected Button button(int x, int y, int w, Component caption, int color, Runnable click) {
        return addRenderableWidget(new Button(ox + Math.round(x * scale), oy + Math.round(y * scale),
                Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(19 * scale)), caption,
                b -> click.run(), narration -> narration.get()) {
            @Override protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                g.pose().pushPose();
                g.pose().translate(getX(), getY(), 0);
                g.pose().scale(scale, scale, 1);
                int face = !active ? 0xffcfc5b9 : isHoveredOrFocused() ? 0xffffffff : color;
                panel(g, 0, 0, w, 18, face, 0xff73565a);
                centered(g, getMessage(), w / 2, 5, INK);
                g.pose().popPose();
            }
        });
    }

    protected final void confirmSettlement() { modal(Dialog.SETTLE); }
    protected void settleRound() {}
    protected void dialogChanged(boolean open) {}
    protected int tipY() { return 154; }

    private void modal(Dialog next) {
        dialog = next;
        dialogChanged(next != Dialog.NONE);
        controls();
    }
    protected void send(int action) { menu.localAction(action); }
    private void leave() {
        if (minecraft.player != null) minecraft.player.closeContainer();
        else super.onClose();
    }

    protected boolean readyForVictory(long now) { return true; }

    @Override public void onClose() {
        if (menu.phase() == GameTableMenu.WON && !victoryVisible) return;
        if (menu.phase() == GameTableMenu.PLAYING) modal(dialog == Dialog.NONE ? Dialog.EXIT : Dialog.NONE);
        else leave();
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (menu.phase() == GameTableMenu.WON && !victoryVisible) return true;
        if (key == 256 || minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override public void tick() {
        super.tick();
        if (minecraft.player == null || !minecraft.player.isAlive() || minecraft.player.isRemoved()) {
            leave();
            return;
        }
        menu.localTick();
        if (menu.phase() == GameTableMenu.LOST) {
            leave();
            return;
        }
        if (displayedPhase != menu.phase()) {
            dialog = Dialog.NONE;
            controls();
        }
        if (victoryVisible && Util.getMillis() - victoryShownAt >= LinkVictory.DURATION_MS) leave();
    }

    @Override public boolean mouseClicked(double mx, double my, int mouseButton) {
        if (menu.phase() == GameTableMenu.WON) {
            if (mouseButton == 0 && victoryVisible) leave();
            return true;
        }
        if (mouseButton != 0 || dialog != Dialog.NONE || menu.phase() != GameTableMenu.PLAYING)
            return super.mouseClicked(mx, my, mouseButton);
        int slot = clickableCard((mx - ox) / scale, (my - oy) / scale);
        if (slot < 0) return super.mouseClicked(mx, my, mouseButton);
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(PigWorldSounds.GAME_TABLE_CLICK.get(), 1));
        send(slot);
        return true;
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        g.fillGradient(0, 0, width, height, 0xbd27202c, 0xda201c29);
        g.pose().pushPose();
        g.pose().translate(ox, oy, 0);
        g.pose().scale(scale, scale, 1);
        if (menu.phase() == GameTableMenu.INTRO) intro(g);
        else {
            board(g, (mx - ox) / scale, (my - oy) / scale);
            drawTierConditions(g);
            tip.draw(g, SIDEBAR_X + SIDEBAR_W / 2, tipY());
            // Item models can write depth near Z=150. Flush before the foreground pass.
            g.flush();
            g.pose().translate(0, 0, 400);
            long now = Util.getMillis();
            if (menu.phase() == GameTableMenu.WON && readyForVictory(now)) {
                if (victoryShownAt < 0) {
                    victoryShownAt = now;
                    minecraft.getSoundManager().play(SimpleSoundInstance.forUI(PigWorldSounds.GAME_TABLE_COMPLETE.get(), 1));
                }
                LinkVictory.draw(g, menu.result(), now - victoryShownAt);
                victoryVisible = now > victoryShownAt;
            } else if (dialog != Dialog.NONE) {
                shade(g);
                panel(g, W / 2 - 107, 75, 214, 82, CREAM, 0xffae8580);
                if (dialog == Dialog.SETTLE) centered(g, text("confirm_settle"), W / 2, 99, INK);
                else {
                    centered(g, text(dialog == Dialog.EXIT ? "confirm_exit" : "confirm_reset"), W / 2, 91, INK);
                    centered(g, text("discard"), W / 2, 108, 0xff80666b);
                }
            }
        }
        g.pose().popPose();
        g.flush();
        g.pose().pushPose();
        g.pose().translate(0, 0, 410);
        for (var widget : renderables) widget.render(g, mx, my, partial);
        g.pose().popPose();
    }

    private void intro(GuiGraphics g) {
        panel(g, W / 2 - 151, 55, 302, 128, 0xfff7ead3, 0xffbb9192);
        panel(g, W / 2 - 69, 42, 138, 25, ROSE, 0xffad8184);
        centered(g, title, W / 2, 50, INK);
        for (int i = 1; i <= 3; i++) {
            int center = W / 2 + (i - 2) * 96;
            boolean earned = i <= menu.best();
            panel(g, center - 46, 74, 92, 73, earned ? 0xffe2f1d9 : 0xfffff8e8, earned ? 0xff89ae97 : 0xffd4b69c);
            drawStars(g, i, center - (i * 13 - 2) / 2, 82, earned);
            boolean rewards = menu.rewardsEnabled();
            drawCondition(g, i, center - 42, rewards ? 100 : 105, 84, INK, true);
            if (rewards) drawCoinReward(g, center, 115, 4 - i);
            centered(g, text(earned ? "completed" : "incomplete"), center, rewards ? 131 : 126, earned ? 0xff396f57 : 0xff856d70);
        }
    }

    private void drawCoinReward(GuiGraphics g, int center, int y, int coins) {
        String amount = "x" + coins;
        int left = center - (16 + 2 + font.width(amount)) / 2;
        g.renderItem(pigCoin, left, y - 4);
        g.drawString(font, amount, left + 18, y, 0xff85603b, false);
    }

    protected void drawCondition(GuiGraphics g, int tier, int left, int top, int width, int color, boolean center) {
        Component label = tierCondition(tier);
        int labelWidth = font.width(label);
        float fit = Math.min(1f, (float)width / Math.max(1, labelWidth));
        float x = center ? left + (width - labelWidth * fit) / 2f : left;
        g.pose().pushPose();
        g.pose().translate(x, top + font.lineHeight * (1 - fit) / 2f, 0);
        g.pose().scale(fit, fit, 1);
        g.drawString(font, label, 0, 0, color, !center);
        g.pose().popPose();
    }

    protected int litStars() { return menu.attainableStars(); }

    private void drawTierConditions(GuiGraphics g) {
        int available = menu.phase() == GameTableMenu.WON ? menu.result() : litStars();
        for (int tier = 1; tier <= 3; tier++) {
            int y = 33 + (tier - 1) * 21;
            boolean lit = tier <= available;
            star(g, SIDEBAR_X + 8, y, 1, lit);
            drawCondition(g, tier, SIDEBAR_X + 26, y + 1, SIDEBAR_W - 30, lit ? 0xffffffff : 0xffa6a4a8, false);
        }
    }

    private static void drawStars(GuiGraphics g, int tier, int x, int y, boolean lit) {
        for (int j = 0; j < tier; j++) star(g, x + j * 13, y, 1, lit);
    }

    protected abstract Component tierCondition(int tier);
    protected abstract void board(GuiGraphics g, float mx, float my);
    protected abstract int clickableCard(double x, double y);
    protected void resetEffects() {}

    protected static float matchCardScale(long ageMs) {
        return Mth.clamp(1f - ageMs / 165f, 0f, 1f);
    }

    protected boolean canHover() { return menu.phase() == GameTableMenu.PLAYING && dialog == Dialog.NONE; }

    protected void renderIcon(GuiGraphics g, int icon, int x, int y) {
        g.renderItem(icons.computeIfAbsent(TableCards.icon(icon), ItemStack::new), x, y);
    }

    private static final int[] CHEST_BANDS = {-14, 10};

    protected static void chest(GuiGraphics g, int x, int y, float open, boolean hover) {
        chest(g, x, y, open, hover, null);
    }

    protected static void chest(GuiGraphics g, int x, int y, float open, boolean hover, Runnable drawInside) {
        int edge = hover ? 0xfffcf0bc : 0xff825858;
        int lift = Math.round(15 * open);
        rounded(g, x - 18, y, 36, 27, edge);
        g.fill(x - 16, y + 2, x + 16, y + 10, 0xff684b4c);
        g.fill(x - 15, y + 3, x + 15, y + 6, 0xff4d3942);
        // Once the clasp clears the front panel, the chest contents can rise behind its rim.
        if (drawInside != null && lift >= 3) {
            chestLid(g, x, y, lift, edge);
            drawInside.run();
            chestFront(g, x, y);
        } else {
            chestFront(g, x, y);
            chestLid(g, x, y, lift, edge);
        }
    }

    private static void chestFront(GuiGraphics g, int x, int y) {
        g.fillGradient(x - 16, y + 10, x + 16, y + 25, 0xffeaa9a2, 0xffce8988);
        g.fill(x - 15, y + 18, x + 15, y + 19, 0xffc58180);
        for (int band : CHEST_BANDS) {
            g.fill(x + band, y + 10, x + band + 4, y + 25, 0xffb37a71);
            g.fill(x + band + 1, y + 11, x + band + 3, y + 14, 0xffffd49d);
        }
    }

    private static void chestLid(GuiGraphics g, int x, int y, int lift, int edge) {
        int lidY = y - 1 - lift;
        if (lift > 0) {
            g.fill(x - 17, lidY + 7, x + 17, y + 3, edge);
            g.fill(x - 15, lidY + 8, x + 15, y + 1, 0xffb07570);
        }
        rounded(g, x - 19, lidY, 38, 11, edge);
        g.fillGradient(x - 17, lidY + 1, x + 17, lidY + 8, 0xffffd3c5, 0xffe5a19a);
        g.fill(x - 14, lidY + 2, x + 13, lidY + 3, 0xffffead6);
        rounded(g, x - 3, lidY + 7, 6, 7, 0xff906c51);
        g.fill(x - 2, lidY + 7, x + 2, lidY + 12, 0xffffdb82);
        g.fill(x - 1, lidY + 9, x + 1, lidY + 11, 0xffb58b50);
    }

    protected void boardFrame(GuiGraphics g) {
        panel(g, 3, 24, 249, 199, 0xffe8c99e, 0xff936f66);
        rounded(g, 8, 29, 239, 188, 0xffbd976e);
        g.fillGradient(10, 31, 245, 215, 0xffd7b488, 0xffcfaa7a);
        panel(g, 83, 5, 90, 24, 0xffffdc9c, 0xffaa7c59);
    }

    protected void timer(GuiGraphics g, int sec, int limit) {
        centered(g, Component.literal(String.format(Locale.ROOT, "%02d:%02d", sec / 60, sec % 60)),
                128, 11, sec > 0 ? INK : 0xffa55558);
        g.fill(90, 23, 166, 25, 0xffcba681);
        g.fill(90, 23, 90 + 76 * sec / limit, 25, 0xffeb9a41);
    }

    protected void counter(GuiGraphics g, Component label, Component value) {
        int center = SIDEBAR_X + SIDEBAR_W / 2;
        panel(g, center - 44, 177, 88, 37, CREAM, 0xffab876f);
        centered(g, label, center, 182, INK);
        centered(g, value, center, 198, 0xff896039);
    }

    private void shade(GuiGraphics g) {
        int margin = (int)(Math.max(width,height) / scale) + 2;
        g.fill(-margin, -margin, W + margin, H + margin, 0xb0211e29);
    }

    protected static final int NOTICE_MS = 2000;

    protected void floatingNotice(GuiGraphics g, Component message, int x, int top, long age) {
        if (age >= NOTICE_MS) return;
        int alpha = Math.round(255 * Mth.clamp((NOTICE_MS - age) / 1300f, 0f, 1f));
        if (alpha < 4) return; // Minecraft treats near-zero text alpha as opaque.
        g.pose().pushPose();
        g.pose().translate(x, top - 24f * age / NOTICE_MS, 260);
        g.drawString(font, message, -font.width(message) / 2, 0, (alpha << 24) | 0xffffff, true);
        g.pose().popPose();
    }

    protected void centered(GuiGraphics g, Component label, int x, int y, int color) {
        g.drawString(font, label, x - font.width(label) / 2, y, color, false);
    }

    protected static void rounded(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
    }

    protected static void panel(GuiGraphics g, int x, int y, int w, int h, int face, int edge) {
        rounded(g, x, y + 2, w, h, edge);
        rounded(g, x, y, w, h, edge);
        rounded(g, x + 1, y, w - 2, h - 1, face);
    }

    private static void star(GuiGraphics g, int x, int y, int size, boolean lit) {
        for (int row = 0; row < STAR.length; row++) {
            String pattern = STAR[row];
            for (int col = 0; col < pattern.length(); col++) {
                if (pattern.charAt(col) == ' ') continue;
                int color = lit ? (row < 4 ? 0xffffdf6b : 0xffefaf36) : 0xff99969a;
                g.fill(x + col * size, y + row * size, x + (col + 1) * size, y + (row + 1) * size, color);
            }
        }
    }
}
