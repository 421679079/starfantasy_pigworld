package com.starfantasy.pigworld.client;

import static com.starfantasy.pigworld.table.GameTableMenu.HIT_STARS_MS;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

final class TableHitStars {
    private record Spark(float dx, float dy, int color) {}
    private record Burst(float x, float y, long start, float scale, Spark[] sparks) {}
    private final RandomSource random = RandomSource.create();
    private final List<Burst> bursts = new ArrayList<>();

    void clear() { bursts.clear(); }

    boolean isEmpty() { return bursts.isEmpty(); }

    void burst(float x, float y, long now) {
        burst(x, y, now, 1);
    }

    void burst(float x, float y, long now, float scale) {
        var sparks = new Spark[5];
        float rotation = random.nextFloat() * Mth.TWO_PI;
        for (int i = 0; i < sparks.length; i++) {
            float angle = rotation + (i + random.nextFloat() * .45f) * Mth.TWO_PI / sparks.length;
            float distance = 10 + random.nextFloat() * 11;
            int color = i % 2 == 0 ? 0xffffcc67 : 0xfffff0ad;
            sparks[i] = new Spark(Mth.cos(angle) * distance, Mth.sin(angle) * distance, color);
        }
        bursts.add(new Burst(x, y, now, scale, sparks));
    }

    void draw(GuiGraphics g, long now) {
        bursts.removeIf(burst -> now - burst.start() >= HIT_STARS_MS);
        for (Burst burst : bursts) {
            if (now < burst.start()) continue;
            float t = (now - burst.start()) / (float)HIT_STARS_MS;
            float travel = (1 - (1 - t) * (1 - t)) * burst.scale();
            float size = 2.5f * burst.scale() * Mth.sin(Mth.PI * t);
            for (Spark spark : burst.sparks()) {
                g.pose().pushPose();
                g.pose().translate(burst.x() + spark.dx() * travel, burst.y() + spark.dy() * travel + 4 * t * t, 240);
                g.pose().scale(size, size, 1);
                g.fill(-1, -2, 1, 2, spark.color());
                g.fill(-2, -1, 2, 1, spark.color());
                g.fill(-1, -1, 1, 1, 0xfffff6d9);
                g.pose().popPose();
            }
        }
    }
}
