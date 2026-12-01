package com.starfantasy.pigworld.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.starfantasy.pigworld.PigWorldContent;
import com.starfantasy.pigworld.PigWorldMod;
import com.starfantasy.pigworld.PigWorldSounds;
import com.starfantasy.pigworld.table.*;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class MergePigScreen extends GameTableScreen<MergePigMenu> {
    private static final float BIN_SCALE = .275f, X = 128 - MergePigRound.WIDTH * BIN_SCALE / 2, Y = 34;
    private static final int[] GOALS = {5, 6, 8};
    private static final ResourceLocation BALLS = PigWorldMod.id("textures/gui/merge_pig/balls.png");
    private static final ItemStack[] ITEMS = {
            new ItemStack(Items.COAL), new ItemStack(Items.RAW_COPPER), new ItemStack(Items.RAW_IRON),
            new ItemStack(Items.RAW_GOLD), new ItemStack(Items.DIAMOND), new ItemStack(Items.ANCIENT_DEBRIS),
            new ItemStack(Items.NETHER_STAR), new ItemStack(Items.DRAGON_EGG), new ItemStack(Items.COMMAND_BLOCK),
            new ItemStack(PigWorldContent.BIG_PIG_LOVE.get())
    };
    private final TableHitStars stars = new TableHitStars();
    private final Map<Integer, MergePigRound.Piece> previous = new HashMap<>();
    private long updatedAt, lastMerge;
    private float aimX = MergePigRound.WIDTH / 2f;
    private Button settle;
    private MergePigMenu.Frame displayed;

    public MergePigScreen(MergePigMenu menu, Inventory inventory, Component title) {
        super(menu, title, TableGame.MERGE_PIG);
    }

    private void animate(MergePigMenu.Frame old, MergePigMenu.Frame frame) {
        updatedAt = Util.getMillis();
        previous.clear();
        if (old == null || old.roundId() != frame.roundId()) resetEffects();
        else for (var p : old.pieces()) previous.put(p.id(), p);
        for (var event : frame.merges()) {
            float r = MergePigRound.radius(event.level()) * BIN_SCALE;
            stars.burst(X + event.x() * BIN_SCALE, Y + event.y() * BIN_SCALE, updatedAt, .26f + r / 15);
            lastMerge = updatedAt;
        }
        if (!frame.merges().isEmpty())
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(PigWorldSounds.GAME_TABLE_HIT.get(), 1));
        if (frame.blastTicks() > 0 && (old == null || old.blastTicks() == 0))
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.GENERIC_EXPLODE, 1, .6f));
    }

    @Override protected void resetEffects() {
        previous.clear();
        stars.clear();
        lastMerge = 0;
    }
    @Override protected boolean readyForVictory(long now) { return now - lastMerge >= GameTableMenu.HIT_STARS_MS; }
    @Override protected int tipY() { return 174; }
    @Override protected void dialogChanged(boolean open) { send(open ? MergePigMenu.PAUSE : MergePigMenu.RESUME); }
    @Override protected void settleRound() { send(MergePigMenu.SETTLE); }
    @Override protected void addPlayButtons() {
        settle = button(285, 130, 72, text("settle"), 0xffffd570, this::confirmSettlement);
        updateSettle();
    }
    private void updateSettle() {
        if (settle != null) settle.visible = settle.active = canHover() && menu.attainableStars() > 0;
    }
    @Override public void tick() {
        super.tick();
        var frame = menu.frame();
        if (frame != null && frame != displayed) {
            animate(displayed, frame);
            displayed = frame;
        }
        updateSettle();
    }

    @Override protected Component tierCondition(int tier) { return text("merge"); }

    @Override protected void drawCondition(GuiGraphics g, int tier, int left, int top, int width, int color, boolean center) {
        Component label = tierCondition(tier);
        int labelWidth = font.width(label);
        int x = center ? left + (width - labelWidth - 19) / 2 : left;
        g.drawString(font, label, x, top, color, !center);
        boolean dim = !center && tier > menu.attainableStars();
        if (dim) g.setColor(.5f, .5f, .5f, 1);
        g.renderItem(ITEMS[GOALS[tier - 1] - 1], x + labelWidth + 3, top - 4);
        if (dim) g.setColor(1, 1, 1, 1);
    }

    private static boolean insideBoard(double x, double y) {
        // The inset play area drawn by boardFrame also includes the margins and item route.
        return x >= 8 && x < 247 && y >= 29 && y < 217;
    }

    @Override protected int clickableCard(double x, double y) {
        var f = menu.frame();
        if (f == null || !f.ready() || !insideBoard(x, y)) return -1;
        return Mth.clamp((int)Math.round(((x - X) / BIN_SCALE - MergePigRound.LEFT) * MergePigMenu.LAST_AIM
                / (MergePigRound.RIGHT - MergePigRound.LEFT)), 0, MergePigMenu.LAST_AIM);
    }

    @Override protected void board(GuiGraphics g, float mx, float my) {
        boardFrame(g);
        centered(g, title, 128, 12, INK);
        long now = Util.getMillis();
        var f = menu.frame();
        var pose = g.pose();
        pose.pushPose();
        pose.translate(X, Y, 0);
        pose.scale(BIN_SCALE, BIN_SCALE, 1);
        drawBin(g);
        if (f != null) {
            if (canHover() && insideBoard(mx, my)) aimX = (mx - X) / BIN_SCALE;
            if (f.blastTicks() == 0 && menu.phase() == GameTableMenu.PLAYING) drawAim(g, f);
            float t = Mth.clamp((now - updatedAt) / 50f, 0, 1);
            for (var p : f.pieces()) {
                var old = previous.getOrDefault(p.id(), p);
                float x = Mth.lerp(t, old.x(), p.x()), y = Mth.lerp(t, old.y(), p.y());
                float r = MergePigRound.radius(p.level());
                if (f.blastTicks() == 0) drawBall(g, x, y, r, p.level(), Mth.lerp(t, old.angle(), p.angle()));
                else {
                    int age = MergePigMenu.BLAST_TICKS - f.blastTicks();
                    int delay = p.id() % 5;
                    if (age < delay + 2) drawBall(g, x, y, r, p.level(), p.angle());
                    if (age >= delay && age < delay + 11)
                        WhackPigScreen.explosion(g, (int)x, (int)y, (int)(r * 2.35f), (age - delay) * 16 / 11);
                }
            }
        }
        pose.popPose();
        drawRoute(g);
        stars.draw(g, now);
    }

    private void drawBin(GuiGraphics g) {
        int w = MergePigRound.WIDTH, h = MergePigRound.HEIGHT, line = MergePigRound.LINE;
        g.fillGradient(0, 0, w, h, 0xfffae9cb, 0xffe5c49d);
        g.fill(0, 0, MergePigRound.LEFT, h, 0xff9c7463);
        g.fill(MergePigRound.RIGHT, 0, w, h, 0xff9c7463);
        g.fill(2, 2, 4, h - 8, 0xfff6ddba);
        g.fill(w - 5, 2, w - 3, h - 8, 0xfff6ddba);
        g.fill(0, MergePigRound.FLOOR, w, h, 0xff90695f);
        g.fill(2, MergePigRound.FLOOR, w - 2, h - 6, 0xffbf947d);
        for (int x = MergePigRound.LEFT; x < MergePigRound.RIGHT; x += 18)
            g.fill(x, line, Math.min(x + 11, MergePigRound.RIGHT), line + 3, 0xffbf7660);
    }

    private void drawAim(GuiGraphics g, MergePigMenu.Frame f) {
        float x = MergePigRound.aim(f.current(), aimX);
        float r = MergePigRound.radius(f.current());
        int guide = (int)x;
        for (int y = (int)(MergePigRound.SPAWN_Y + r + 5); y < MergePigRound.FLOOR; y += 14)
            g.fill(guide, y, guide + 2, y + 6, 0x427c6757);
        int tip = (int)(MergePigRound.SPAWN_Y - r - 3);
        g.fill(guide - 3, tip - 3, guide + 4, tip - 1, 0xff816659);
        g.fill(guide - 1, tip - 1, guide + 2, tip + 1, 0xff816659);
        if (!f.ready()) g.setColor(1, 1, 1, .58f);
        drawBall(g, x, MergePigRound.SPAWN_Y, r, f.current(), 0);
        if (!f.ready()) g.setColor(1, 1, 1, 1);
    }

    static void drawBall(GuiGraphics g, float x, float y, float r, int level, float angle) {
        int index = Math.min(level, ITEMS.length) - 1;
        var pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(r / 32, r / 32, 1);
        RenderSystem.enableBlend();
        g.blit(BALLS, -32, -32, 64 * index, 0, 64, 64, 640, 64);
        pose.mulPose(Axis.ZP.rotation(angle));
        pose.scale(2.86f, 2.86f, .08f);
        g.renderItem(ITEMS[index], -8, -8);
        pose.popPose();
    }

    private void drawRoute(GuiGraphics g) {
        panel(g, 28, 191, 200, 23, 0xffffefd2, 0xffb28c73);
        for (int i = 0; i < ITEMS.length; i++) {
            int x = 40 + 19 * i;
            drawBall(g, x, 202, 7.5f, i + 1, 0);
            if (i + 1 < ITEMS.length) {
                g.fill(x + 9, 201, x + 10, 204, 0xffb88f73);
                g.fill(x + 10, 202, x + 11, 203, 0xffb88f73);
            }
        }
    }
}
