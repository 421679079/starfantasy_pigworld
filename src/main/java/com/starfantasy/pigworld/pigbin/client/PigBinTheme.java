package com.starfantasy.pigworld.pigbin.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.starfantasy.pigworld.pigbin.PigBinModule;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public final class PigBinTheme {
    public static final int PIG_LOOP_MS = 2880;
    private static final ResourceLocation[] PIG = new ResourceLocation[58];
    static {
        for (int i = 0; i < PIG.length; i++) PIG[i] = new ResourceLocation(PigBinModule.MOD_ID,
                "textures/gui/pig/pig_" + String.format(java.util.Locale.ROOT, "%02d", i) + ".png");
    }
    private PigBinTheme() { }

    static void shell(GuiGraphics g, int x, int y, int width, int height) {
        g.fill(x + 3, y + 4, x + width + 3, y + height + 4, 0x99070912);
        ShopButton.frame(g, x, y, width, height, 0xFFC995B0, 0xFF40363E, 0xFF302A30);
        ShopButton.frame(g, x + 4, y + 4, width - 8, 26, 0xFF79616F, 0xFF584651, 0xFF453741);
        g.fill(x + 10, y + 29, x + width - 10, y + 30, 0xFFC995B0);
        pig(g, x + 9, y + 5, 24);
        for (int cx : new int[]{x + 3, x + width - 4}) {
            for (int cy : new int[]{y + 3, y + height - 4}) {
                g.fill(cx - 1, cy, cx + 2, cy + 1, ShopButton.GOLD);
                g.fill(cx, cy - 1, cx + 1, cy + 2, ShopButton.GOLD);
            }
        }
    }

    static void pig(GuiGraphics g, int x, int y, int size) {
        drawPig(g, x, y, size, Util.getMillis() % PIG_LOOP_MS);
    }

    public static void drawPig(GuiGraphics g, int x, int y, int size, long elapsedMs) {
        int frame = (int)(Math.min(PIG_LOOP_MS - 1, Math.max(0, elapsedMs)) * PIG.length / PIG_LOOP_MS);
        RenderSystem.enableBlend();
        g.blit(PIG[frame], x, y, size, size, 0, 0, 64, 64, 64, 64);
        RenderSystem.disableBlend();
    }

    static void panel(GuiGraphics g, int x, int y, int width, int height) {
        ShopButton.frame(g, x, y, width, height, 0xFF79616F, 0xFF584651, 0xFF453741);
    }

    static void slot(GuiGraphics g, int x, int y) {
        ShopButton.frame(g, x, y, 18, 18, 0xFF806674, 0xFF332A31, 0xFF4A3B45);
    }
}
