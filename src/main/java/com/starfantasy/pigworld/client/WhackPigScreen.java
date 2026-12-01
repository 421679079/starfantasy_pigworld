package com.starfantasy.pigworld.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.starfantasy.pigworld.PigWorldMod;
import com.starfantasy.pigworld.PigWorldSounds;
import com.starfantasy.pigworld.pigbin.client.PigBinTheme;
import com.starfantasy.pigworld.table.WhackPigMenu;
import com.starfantasy.pigworld.table.TableGame;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

public final class WhackPigScreen extends GameTableScreen<WhackPigMenu> {
    private static final ResourceLocation BOMB_PIG = PigWorldMod.id("textures/gui/whack_pig/blast_pig.png");
    private static final ResourceLocation[] EXPLOSION = new ResourceLocation[16];
    static {
        for (int i = 0; i < EXPLOSION.length; i++)
            EXPLOSION[i] = new ResourceLocation("minecraft", "textures/particle/explosion_" + i + ".png");
    }
    private record Penalty(int cell, long at) {}
    private final List<Penalty> penalties = new ArrayList<>();
    private final TableHitStars stars = new TableHitStars();
    private final int[] lastStages = new int[WhackPigMenu.CELLS];
    private final int[] lastActions = new int[WhackPigMenu.CELLS];
    private final long[] changedAt = new long[WhackPigMenu.CELLS];

    public WhackPigScreen(WhackPigMenu menu, Inventory inventory, Component title) {
        super(menu, title, TableGame.WHACK_PIG);
    }

    @Override protected Component tierCondition(int tier) {
        if (tier == 1) return text("whack_goal", WhackPigMenu.GOAL);
        return text("time_remaining", tier == 3 ? WhackPigMenu.THREE_STAR_SECONDS : 0);
    }

    @Override protected boolean readyForVictory(long now) {
        if (menu.caught() != WhackPigMenu.GOAL) return false;
        for (int cell = 0; cell < WhackPigMenu.CELLS; cell++) {
            if (menu.stage(cell) == WhackPigMenu.ROLL) return stageAge(cell, now) >= WhackPigMenu.ROLL_MS;
        }
        return false;
    }

    private long stageAge(int cell, long now) {
        return menu.stage(cell) == lastStages[cell] && menu.action(cell) == lastActions[cell] ? now - changedAt[cell] : 0;
    }

    private static int x(int cell) { return 31 + cell % WhackPigMenu.WIDTH * 48; }
    private static int y(int cell) { return 53 + cell / WhackPigMenu.WIDTH * 34; }

    @Override protected int clickableCard(double mx, double my) {
        for (int cell = 0; cell < WhackPigMenu.CELLS; cell++) {
            int stage = menu.stage(cell);
            if ((stage == WhackPigMenu.PIG || stage == WhackPigMenu.BOMB)
                    && Math.abs(mx - x(cell)) <= 16 && my >= y(cell) - 13 && my <= y(cell) + 20)
                return menu.action(cell);
        }
        return -1;
    }

    @Override protected void resetEffects() {
        stars.clear();
        penalties.clear();
    }

    @Override public void tick() {
        super.tick();
        long now = Util.getMillis();
        for (int cell = 0; cell < WhackPigMenu.CELLS; cell++) {
            int stage = menu.stage(cell), action = menu.action(cell);
            if (lastStages[cell] == stage && lastActions[cell] == action) continue;
            lastStages[cell] = stage;
            lastActions[cell] = action;
            changedAt[cell] = now;
            if (stage == WhackPigMenu.HIT || stage == WhackPigMenu.ROLL) {
                stars.burst(x(cell), y(cell) + 1, now);
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(PigWorldSounds.GAME_TABLE_HIT.get(), 1));
            } else if (stage == WhackPigMenu.EXPLOSION) {
                penalties.add(new Penalty(cell, now));
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.GENERIC_EXPLODE, 1, .65f));
            }
        }
    }

    @Override protected void board(GuiGraphics g, float mx, float my) {
        boardFrame(g);
        timer(g, menu.seconds(), WhackPigMenu.LIMIT);
        int hover = canHover() ? clickableCard(mx, my) : -1;
        long now = Util.getMillis();
        for (int cell = 0; cell < WhackPigMenu.CELLS; cell++) {
            int stage = menu.stage(cell);
            long age = stageAge(cell, now);
            g.pose().pushPose();
            g.pose().translate(x(cell), y(cell), 0);
            g.pose().scale(.73f, .73f, 1);
            drawCell(g, stage, age, hover == menu.action(cell));
            g.pose().popPose();
        }
        stars.draw(g, now);
        penalties.removeIf(penalty -> now - penalty.at() >= NOTICE_MS);
        for (var penalty : penalties)
            floatingNotice(g, text("whack_penalty"), x(penalty.cell()), y(penalty.cell()) + 2, now - penalty.at());

        counter(g, text("whack_caught"), text("pair_progress", menu.caught(), WhackPigMenu.GOAL));
    }

    static void drawBombPig(GuiGraphics g, int x, int y, int size) {
        RenderSystem.enableBlend();
        g.blit(BOMB_PIG, x, y, size, size, 0, 0, 64, 64, 64, 64);
        RenderSystem.disableBlend();
    }

    private void drawCell(GuiGraphics g, int stage, long age, boolean hover) {
        boolean peeking = stage == WhackPigMenu.PIG || stage == WhackPigMenu.BOMB;
        if (menu.phase() == WhackPigMenu.WON) {
            stage = switch (stage) {
                case WhackPigMenu.HIT -> age < WhackPigMenu.HIT_STARS_MS ? stage : WhackPigMenu.CLOSED;
                case WhackPigMenu.ROLL -> age < WhackPigMenu.ROLL_MS ? stage : WhackPigMenu.CLOSED;
                case WhackPigMenu.EXPLOSION -> age < WhackPigMenu.BLAST_MS ? stage : WhackPigMenu.CLOSED;
                default -> WhackPigMenu.CLOSED;
            };
        }
        float rise = stage == WhackPigMenu.CLOSED ? 0 : 1;
        if (rise > 0 && peeking) {
            rise = Mth.clamp(age / 140f, 0, 1) * Mth.clamp((WhackPigMenu.PEEK_MS - age) / 140f, 0, 1);
        }
        rounded(g, -20, 25, 40, 5, 0xffbc936f);
        if (stage == WhackPigMenu.PIG || stage == WhackPigMenu.BOMB || stage == WhackPigMenu.ROLL) {
            int size = Math.round(32 * rise);
            boolean bomb = stage == WhackPigMenu.BOMB;
            long rollAge = stage == WhackPigMenu.ROLL ? age : 0;
            chest(g, 0, 0, rise, hover, () -> {
                int left = -size / 2, top = 16 - size;
                if (bomb) drawBombPig(g, left, top, size);
                else PigBinTheme.drawPig(g, left, top, size, rollAge);
            });
            return;
        }
        chest(g, 0, 0, rise, hover);
        if (stage == WhackPigMenu.EXPLOSION) {
            int frame = (int)Math.min(EXPLOSION.length - 1, age * EXPLOSION.length / WhackPigMenu.BLAST_MS);
            explosion(g, 0, 3, 46, frame);
        }
    }

    static void explosion(GuiGraphics g, int x, int y, int size, int frame) {
        RenderSystem.enableBlend();
        g.blit(EXPLOSION[frame], x - size / 2, y - size / 2, size, size, 0, 0, 32, 32, 32, 32);
        RenderSystem.disableBlend();
    }
}
