package com.starfantasy.pigworld.client;

import com.starfantasy.pigworld.PigWorldSounds;
import com.starfantasy.pigworld.pigbin.client.PigBinTheme;
import com.starfantasy.pigworld.table.HidePigMenu;
import com.starfantasy.pigworld.table.TableGame;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

public final class HidePigScreen extends GameTableScreen<HidePigMenu> {
    private static final int Y = 137, EMERGE_MS = 320;
    private final TableHitStars stars = new TableHitStars();
    private int seenDeal;
    private int lastWatchClick = -1;
    private long watchAt, revealAt = -1;

    public HidePigScreen(HidePigMenu menu, Inventory inventory, Component title) { super(menu, title, TableGame.HIDE_PIG); }

    @Override protected Component tierCondition(int tier) { return text("find_pig", tier); }
    @Override protected int litStars() { return menu.found(); }

    private static int x(int slot) { return 36 + slot * 46; }
    private boolean correct() { return menu.picked() == menu.answer(); }

    @Override protected void resetEffects() { stars.clear(); }

    @Override public void tick() {
        super.tick();
        if (menu.phase() != HidePigMenu.PLAYING) return;
        long now = Util.getMillis();
        if (seenDeal != menu.deal()) {
            stars.clear();
            seenDeal = menu.deal();
            watchAt = now;
            lastWatchClick = -1;
            revealAt = -1;
        }
        if (menu.stage() == HidePigMenu.REVEAL && menu.picked() >= 0 && menu.answer() >= 0) {
            if (revealAt < 0) {
                revealAt = now;
                if (correct()) stars.burst(x(menu.answer()), Y - 4, now);
                var sound = correct() ? PigWorldSounds.GAME_TABLE_HIT : PigWorldSounds.GAME_TABLE_FAILED;
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound.get(), 1));
            }
            if (now - revealAt >= EMERGE_MS + PigBinTheme.PIG_LOOP_MS) menu.finishRevealAnimation();
        }
    }

    private boolean canGuess(long age) {
        return menu.stage() == HidePigMenu.GUESS && seenDeal == menu.deal() && age >= menu.watchTicks() * 50L;
    }

    @Override protected int clickableCard(double mx, double my) {
        if (!canGuess(Util.getMillis() - watchAt) || my < Y - 1 || my > Y + 27) return -1;
        for (int slot = 0; slot < HidePigMenu.BOXES; slot++) if (Math.abs(mx - x(slot)) <= 18) return slot;
        return -1;
    }

    @Override protected void board(GuiGraphics g, float mx, float my) {
        boardFrame(g);
        centered(g, text("hide_round", menu.round(), HidePigMenu.ROUNDS), 128, 13, INK);
        long now = Util.getMillis();
        long age = seenDeal == menu.deal() ? now - watchAt : 0;
        boolean reveal = menu.stage() == HidePigMenu.REVEAL;
        String prompt = reveal ? (correct() ? "hide_right" : "hide_wrong") : canGuess(age) ? "hide_choose" : "hide_watch";
        centered(g, text(prompt), 128, 59, INK);
        // The fixed shadows also mark the five landing spots while the chests are moving.
        for (int i = 0; i < HidePigMenu.BOXES; i++) rounded(g, x(i) - 19, Y + 25, 38, 5, 0xffbc936f);
        if (reveal) drawReveal(g, revealAt < 0 ? 0 : now - revealAt);
        else if (age < menu.introTicks() * 50L) drawHiding(g, age);
        else drawShuffle(g, age - menu.introTicks() * 50L, canHover() ? clickableCard(mx, my) : -1);
        stars.draw(g, now);
    }

    private static float fraction(long age, int duration) { return Mth.clamp((float)age / duration, 0, 1); }
    private static float ease(float t) { return t * t * (3 - 2 * t); }

    private void playWatchClick(int cue) {
        if (cue <= lastWatchClick) return;
        lastWatchClick = cue;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(PigWorldSounds.GAME_TABLE_CLICK.get(), 1));
    }

    private void drawHiding(GuiGraphics g, long age) {
        boolean first = menu.round() == 1;
        float arrive = first ? ease(fraction(age - 350, 520)) : ease(fraction(age, 620));
        long sinkingFor = age - (first ? 1370 : 700);
        if (sinkingFor >= 0) playWatchClick(0);
        float sink = ease(fraction(sinkingFor, first ? 390 : 280));
        float close = first ? ease(fraction(age - 1670, 240)) : ease(fraction(age - 900, 240));
        if (!first || age >= 300) {
            int y = first ? Y + Math.round(14 * (1 - ease(fraction(age - 300, 300)))) : Y;
            for (int i = 0; i < HidePigMenu.BOXES; i++) {
                boolean wasOpen = !first && (i == menu.lastAnswer() || i == menu.lastPick());
                float lid = wasOpen ? 1 - ease(fraction(age, 320)) : 0;
                if (i == menu.initialBox()) lid = (first || wasOpen ? 1 : ease(fraction(age - 170, 300))) * (1 - close);
                chest(g, x(i), y, lid, false);
            }
        }
        if (sink < 1) {
            int pigX = Math.round(Mth.lerp(arrive, first ? 128 : x(menu.lastAnswer()), x(menu.initialBox())));
            int size = Math.round(38 * (1 - sink));
            int bottom = Math.round(Y - 4 - 12 * Mth.sin(arrive * Mth.PI) + 8 * sink);
            PigBinTheme.drawPig(g, pigX - size / 2, bottom - size, size, 0);
        }
    }

    private void drawShuffle(GuiGraphics g, long elapsed, int hover) {
        int duration = menu.swapTicks() * 50;
        int step = (int)Math.min(HidePigMenu.SWAPS, elapsed / duration);
        if (step == HidePigMenu.SWAPS) {
            for (int i = 0; i < HidePigMenu.BOXES; i++) chest(g, x(i), Y, 0, i == hover);
            return;
        }
        playWatchClick(step + 1);
        var move = menu.exchange(step);
        float angle = Mth.PI * fraction(elapsed % duration, duration);
        float travel = (1 - Mth.cos(angle)) * .5f;
        var outer = move.first();
        var inner = move.second();
        boolean overlap = inner != null && outer.to() > inner.from();
        if (overlap && inner.to() - inner.from() > outer.to() - outer.from()) {
            outer = move.second();
            inner = move.first();
        }
        // Give crossing spans different arc heights so all four chests stay visible at the midpoint.
        float lift = Mth.sin(angle);
        int outerHeight = overlap ? 54 : outer.to() - outer.from() > 2 ? 32 : 25;
        int outerArc = Math.round(outerHeight * lift);
        int innerArc = Math.round(25 * lift);
        movingChest(g, outer.from(), outer.to(), travel, -outerArc);
        if (inner != null) movingChest(g, inner.from(), inner.to(), travel, -innerArc);
        for (int i = 0; i < HidePigMenu.BOXES; i++) if (move.destination(i) == i) chest(g, x(i), Y, 0, false);
        if (inner != null) movingChest(g, inner.to(), inner.from(), travel, innerArc);
        movingChest(g, outer.to(), outer.from(), travel, outerArc);
    }

    private static void movingChest(GuiGraphics g, int from, int to, float travel, int yOffset) {
        chest(g, Math.round(Mth.lerp(travel, x(from), x(to))), Y + yOffset, 0, false);
    }

    private void drawReveal(GuiGraphics g, long age) {
        for (int i = 0; i < HidePigMenu.BOXES; i++) {
            float open = i == menu.answer() || i == menu.picked() ? ease(fraction(age, 210)) : 0;
            chest(g, x(i), Y, open, false);
        }
        float up = ease(fraction(age, EMERGE_MS));
        if (up > 0) {
            int size = Math.round(38 * up);
            int bottom = Math.round(Y + 6 - 10 * up);
            PigBinTheme.drawPig(g, x(menu.answer()) - size / 2, bottom - size, size, Math.max(0, age - EMERGE_MS));
        }
    }

}
