package com.starfantasy.pigworld.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.starfantasy.pigworld.PigWorldMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

final class LinkVictory {
    static final int DURATION_MS = 2650;
    private static final ResourceLocation SHEET = PigWorldMod.id("textures/gui/link_victory.png");
    private static final int CELL = 144, EMPTY_STAR = 7, GOLD_STAR = 8, SPARK = 9, HALO = 10, GLOW = 11;
    // The atlas contains C, O, M, P, L, E, T. The last E reuses the same artwork.
    private static final int[] GLYPHS = {0, 1, 2, 3, 4, 5, 6, 5};
    private static final int[] X = {-312, -219, -119, -20, 65, 146, 231, 316};
    private static final int[] ANGLE = {-9, -6, -4, -1, 2, 4, 7, 10};
    private static final float[] LETTER_TIMES = {0, .16f, .29f, .41f, .53f};
    private static final float[] LETTER_SCALE = {.10f, 1.21f, .95f, 1.025f, 1};
    private static final float[] LETTER_Y = {32, -12, 3, 0, 0};
    private static final float[] STAR_TIMES = {0, .13f, .26f, .40f};
    private static final float[] STAR_SCALE = {.97f, 1.23f, .96f, 1};

    static void draw(GuiGraphics g, int stars, long ageMs) {
        float time = ageMs / 1000f;
        var pose = g.pose();
        pose.pushPose();
        pose.translate(128, 114, 0);
        pose.scale(.295f, .295f, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        sprite(g, GLOW, 0, 0, 5.70f, 3.24f, 0, .82f * progress(time, .40f));
        for (int i = 0; i < 3; i++) drawStar(g, time, i, stars);
        for (int i = 0; i < GLYPHS.length; i++) {
            float age = time - .14f - i * .10f;
            float scale = 1.02f * keyframe(age, LETTER_TIMES, LETTER_SCALE);
            float y = 55 + 23 * Mth.square(X[i] / 348f) + keyframe(age, LETTER_TIMES, LETTER_Y);
            float tilt = (i % 2 == 0 ? -10 : 11) * (1 - progress(age, .27f));
            sprite(g, GLYPHS[i], X[i], y, scale, scale, ANGLE[i] + tilt, progress(age, .065f));
        }
        sparkle(g, time - .53f, -345, 12, -12, -16, .28f);
        sparkle(g, time - .78f, -312, 80, -10, 12, .19f);
        sparkle(g, time - .91f, 327, 12, 12, -18, .32f);
        sparkle(g, time - 1.10f, 299, 98, 10, 12, .2f);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        pose.popPose();
    }

    private static void drawStar(GuiGraphics g, float time, int i, int earned) {
        float x = (i - 1) * 109;
        float y = i == 1 ? -94 : -73;
        float radius = i == 1 ? 49 : 38;
        float age = time - 1.01f - i * .30f;
        boolean lit = i < earned && age >= 0;
        float intro = progress(time, .23f);
        float size = radius / 49 * (.87f + .13f * intro);
        y += (1 - intro) * 8;
        if (lit) {
            size *= keyframe(age, STAR_TIMES, STAR_SCALE);
            y -= 7 * Mth.sin(Mth.PI * progress(age, .32f));
            float halo = radius * 1.9f / 64;
            sprite(g, HALO, x, y, halo, halo, 0, .2f + .74f * (1 - progress(age, .49f)));
        }
        float angle = (i - 1) * 12;
        sprite(g, EMPTY_STAR, x, y, size, size, angle, intro);
        if (lit) {
            sprite(g, GOLD_STAR, x, y, size, size, angle, progress(age, .11f));
            sparkle(g, age, x - radius * .76f, y - radius * .61f, -18, -14, .27f);
            sparkle(g, age - .03f, x + radius * .66f, y - radius * .72f, 15, -17, .20f);
            sparkle(g, age - .05f, x + radius * .88f, y + radius * .12f, 20, 3, .16f);
        }
    }

    private static void sparkle(GuiGraphics g, float age, float x, float y, float dx, float dy, float size) {
        if (age <= 0 || age >= .53f) return;
        float travel = age / .53f;
        float alpha = Mth.sin(Mth.PI * travel);
        sprite(g, SPARK, x + dx * travel, y + dy * travel, size * alpha, size * alpha, 12 * travel, alpha);
    }

    private static float progress(float age, float duration) {
        return Mth.clamp(age / duration, 0, 1);
    }

    private static float keyframe(float t, float[] times, float[] values) {
        for (int i = 1; i < times.length; i++) {
            if (t <= times[i]) {
                float u = progress(t - times[i - 1], times[i] - times[i - 1]);
                return Mth.lerp(u * u * (3 - 2 * u), values[i - 1], values[i]);
            }
        }
        return values[values.length - 1];
    }

    private static void sprite(GuiGraphics g, int cell, float x, float y, float sx, float sy, float angle, float opacity) {
        if (opacity <= 0) return;
        var pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(angle));
        pose.scale(sx, sy, 1);
        RenderSystem.setShaderColor(1, 1, 1, opacity);
        g.blit(SHEET, -CELL / 2, -CELL / 2, (float)(cell % 4 * CELL), (float)(cell / 4 * CELL),
                CELL, CELL, CELL * 4, CELL * 3);
        pose.popPose();
    }

    private LinkVictory() {}
}
