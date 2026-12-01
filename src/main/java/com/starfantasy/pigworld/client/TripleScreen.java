package com.starfantasy.pigworld.client;

import com.starfantasy.pigworld.PigWorldSounds;
import com.starfantasy.pigworld.table.TripleLayout;
import com.starfantasy.pigworld.table.TripleMenu;
import com.starfantasy.pigworld.table.TableGame;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

public final class TripleScreen extends GameTableScreen<TripleMenu> {
    private static final int X = 40, Y = 32, STEP = 22, TRAY_X = 44, TRAY_Y = 188;
    private Button assistButton;
    private record Pop(int icon, long start) {}
    private final List<Pop> pops = new ArrayList<>();
    private long autoAssistAt = -1;

    public TripleScreen(TripleMenu menu, Inventory inventory, Component title) {
        super(menu, title, TableGame.TRIPLE);
        menu.onMatch(this::matched);
    }

    @Override public void removed() {
        menu.onMatch(null);
        super.removed();
    }

    private void matched(TripleMenu.Match match) {
        long now = Util.getMillis();
        pops.add(new Pop(match.icon(), now));
        if (match.automatic()) autoAssistAt = now;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(PigWorldSounds.GAME_TABLE_HIT.get(), 1));
    }

    @Override protected Component tierCondition(int tier) {
        if (tier == 1) return text("tier1");
        return text("assist_limit", tier == 3 ? TripleMenu.THREE_STAR_ASSISTS : TripleMenu.TWO_STAR_ASSISTS);
    }

    @Override protected void addPlayButtons() {
        assistButton = button(277, 186, 88, text("assist"), 0xffffde96, () -> send(TripleMenu.ASSIST));
        assistButton.active = menu.canAssist();
    }

    @Override public void tick() {
        super.tick();
        if (assistButton != null) assistButton.active = menu.canAssist();
    }

    @Override protected void resetEffects() {
        pops.clear();
        autoAssistAt = -1;
    }

    @Override protected int clickableCard(double mx, double my) {
        long occupied = menu.occupied();
        for (int i = TripleLayout.SIZE - 1; i >= 0; i--) {
            if (menu.tile(i) == 0) continue;
            var pos = menu.layout().tile(i);
            int x = X + pos.x() * STEP / 2, y = Y + pos.y() * STEP / 2;
            if (mx >= x && mx < x + STEP - 1 && my >= y && my < y + STEP)
                return menu.layout().available(i, occupied) ? i : -1;
        }
        return -1;
    }

    @Override protected void board(GuiGraphics g, float mx, float my) {
        boardFrame(g);
        centered(g, text("assists", menu.assists()), 128, 13, INK);
        int hover = canHover() ? clickableCard(mx, my) : -1;
        for (int i = 0; i < TripleLayout.SIZE; i++) {
            int icon = menu.tile(i);
            if (icon == 0) continue;
            var pos = menu.layout().tile(i);
            int x = X + pos.x() * STEP / 2, y = Y + pos.y() * STEP / 2;
            g.pose().pushPose();
            // Keep vanilla item models inside their card's depth layer, below the next layer and modal dialogs.
            g.pose().translate(x, y, pos.layer() * 40);
            g.pose().scale(1, 1, .08f);
            int face = i == hover ? 0xffffe3c5 : 0xfffff8e9;
            panel(g, 0, 0, STEP - 1, STEP - 2, face, 0xffa87962);
            renderIcon(g, icon, 3, 2);
            g.pose().popPose();
        }
        panel(g, TRAY_X - 4, TRAY_Y - 3, 174, 28, 0xffb78377, 0xff906960);
        for (int i = 0; i < TripleMenu.CAPACITY; i++) {
            int x = TRAY_X + i * 24;
            rounded(g, x, TRAY_Y, 22, 22, 0xffe8c6ac);
            int icon = menu.tray(i);
            if (icon != 0) {
                panel(g, x, TRAY_Y, 22, 20, CREAM, 0xffbd947a);
                renderIcon(g, icon, x + 3, TRAY_Y + 2);
            }
        }
        long now = Util.getMillis();
        pops.removeIf(pop -> now - pop.start() >= 360);
        for (int i = 0; i < pops.size(); i++) {
            float x = 128 + (i - (pops.size() - 1) / 2f) * 14;
            drawMatch(g, pops.get(i), x, now);
        }
        drawAutoAssistNotice(g);
    }

    private void drawAutoAssistNotice(GuiGraphics g) {
        if (autoAssistAt < 0) return;
        long age = Util.getMillis() - autoAssistAt;
        floatingNotice(g, text("auto_assist"), TRAY_X + (TripleMenu.CAPACITY - 1) * 12 + 11,
                TRAY_Y - font.lineHeight - 4, age);
    }

    private void drawMatch(GuiGraphics g, Pop pop, float center, long now) {
        float t = (now - pop.start()) / 360f;
        g.pose().pushPose();
        g.pose().translate(center, TRAY_Y - 3 - 11*t, 210);
        g.pose().scale(1 - .7f*t, 1 - .7f*t, .08f);
        renderIcon(g, pop.icon(), -8, -12);
        for (int i = 0; i < 6; i++) {
            float angle = Mth.TWO_PI * i / 6;
            int x = Math.round((9 + 17*t) * Mth.cos(angle)), y = Math.round((6 + 10*t) * Mth.sin(angle)) - 4;
            g.fill(x - 2, y, x + 3, y + 1, 0xffffdf79);
            g.fill(x, y - 2, x + 1, y + 3, 0xfffff4b0);
        }
        g.pose().popPose();
    }
}
