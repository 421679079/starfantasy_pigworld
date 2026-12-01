package com.starfantasy.pigworld.client;

import com.starfantasy.pigworld.PigWorldContent;
import com.starfantasy.pigworld.PigWorldSounds;
import com.starfantasy.pigworld.table.MemoryMenu;
import com.starfantasy.pigworld.table.TableGame;
import java.util.Arrays;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class MemoryScreen extends GameTableScreen<MemoryMenu> {
    private static final int X = 21, Y = 63, STEP_X = 36, STEP_Y = 40, CARD_W = 32, CARD_H = 35;
    private static final int FLIP_MS = 150, MATCH_HOLD_MS = 100;
    private final TableHitStars stars = new TableHitStars();
    private final ItemStack cardBack = new ItemStack(PigWorldContent.BIG_PIG_LOVE.get());
    private final int[] shown = new int[MemoryMenu.SIZE], previous = new int[MemoryMenu.SIZE];
    private final long[] changedAt = new long[MemoryMenu.SIZE];
    private final long[] shrinkAt = new long[MemoryMenu.SIZE];

    public MemoryScreen(MemoryMenu menu, Inventory inventory, Component title) {
        super(menu, title, TableGame.MEMORY);
    }

    @Override protected Component tierCondition(int tier) {
        if (tier == 1) return text("tier1");
        return text("mistake_limit", tier == 3 ? MemoryMenu.THREE_STAR_MISTAKE_LIMIT : MemoryMenu.TWO_STAR_MISTAKE_LIMIT);
    }

    @Override protected int clickableCard(double mx, double my) {
        double x = mx - X, y = my - Y;
        if (x < 0 || y < 0 || x >= STEP_X * MemoryMenu.WIDTH || y >= STEP_Y * MemoryMenu.HEIGHT
                || x % STEP_X >= CARD_W || y % STEP_Y >= CARD_H || menu.showingMismatch()) return -1;
        int cell = (int)(y / STEP_Y) * MemoryMenu.WIDTH + (int)(x / STEP_X);
        return menu.face(cell) == 0 ? cell : -1;
    }

    private void schedulePair(int cell, int face, long now) {
        for (int other = 0; other < MemoryMenu.SIZE; other++) {
            if (other == cell || menu.face(other) != face) continue;
            long start = now + FLIP_MS + MATCH_HOLD_MS;
            scheduleRemoval(cell, start);
            scheduleRemoval(other, start);
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(PigWorldSounds.GAME_TABLE_HIT.get(), 1));
            return;
        }
    }

    private static float centerX(int cell) { return X + cell % MemoryMenu.WIDTH * STEP_X + CARD_W / 2f; }
    private static float centerY(int cell) { return Y + cell / MemoryMenu.WIDTH * STEP_Y + CARD_H / 2f; }

    private void scheduleRemoval(int cell, long start) {
        shrinkAt[cell] = start;
        stars.burst(centerX(cell), centerY(cell), start);
    }

    @Override protected void resetEffects() {
        stars.clear();
        Arrays.fill(shown, 0);
        Arrays.fill(previous, 0);
        Arrays.fill(changedAt, 0);
        Arrays.fill(shrinkAt, 0);
    }

    @Override protected boolean readyForVictory(long now) {
        return menu.matchedPairs() == MemoryMenu.SIZE / 2 && stars.isEmpty();
    }

    @Override protected void board(GuiGraphics g, float mx, float my) {
        boardFrame(g);
        centered(g, text("mistakes", menu.mistakes()), 128, 13, INK);
        int hover = canHover() ? clickableCard(mx, my) : -1;
        long now = Util.getMillis();
        for (int cell = 0; cell < MemoryMenu.SIZE; cell++) drawCard(g, cell, hover == cell, now);
        stars.draw(g, now);
        counter(g, text("pairs_matched"), text("pair_progress", menu.matchedPairs(), MemoryMenu.SIZE / 2));
    }

    private void drawCard(GuiGraphics g, int cell, boolean hover, long now) {
        int face = menu.face(cell);
        if (shown[cell] != face) {
            if (Math.abs(shown[cell]) != Math.abs(face)) {
                previous[cell] = Math.max(0, shown[cell]);
                changedAt[cell] = now;
            }
            if (face >= 0) {
                shrinkAt[cell] = 0;
                if (shown[cell] < 0) {
                    stars.clear();
                    changedAt[cell] = 0;
                }
            } else if (shrinkAt[cell] == 0) {
                schedulePair(cell, face, now);
            }
            shown[cell] = face;
        }
        float shrink = shrinkAt[cell] == 0 ? 1 : matchCardScale(now - shrinkAt[cell]);
        if (shrink == 0) return;
        float t = Math.min(1f, (now - changedAt[cell]) / (float)FLIP_MS);
        int side = t < .5f ? previous[cell] : face;
        g.pose().pushPose();
        g.pose().translate(centerX(cell), centerY(cell), 0);
        g.pose().scale(shrink * Math.max(.04f, Math.abs(2 * t - 1)), shrink, 1);
        g.pose().translate(-CARD_W / 2f, -CARD_H / 2f, 0);
        if (side == 0) {
            panel(g, 0, 0, CARD_W, CARD_H, hover ? 0xffffe7dd : 0xfff8c9c8, 0xff996b76);
            rounded(g, 3, 3, CARD_W - 6, CARD_H - 6, 0xffeaa6ad);
            rounded(g, 4, 4, CARD_W - 8, CARD_H - 8, hover ? 0xffffe1d9 : 0xfff7c2c2);
            g.pose().translate(4, 5, 0);
            g.pose().scale(1.5f, 1.5f, 1);
            g.renderItem(cardBack, 0, 0);
        } else {
            panel(g, 0, 0, CARD_W, CARD_H, side < 0 ? 0xffd0efdc : 0xfffff8e9,
                    side < 0 ? 0xff79a38c : 0xffbc986f);
            g.pose().translate(5, 6, 0);
            g.pose().scale(1.375f, 1.375f, 1);
            renderIcon(g, Math.abs(side), 0, 0);
        }
        g.pose().popPose();
    }
}
