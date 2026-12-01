package com.starfantasy.pigworld.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Vanilla chest frame and slot regions, resolved through the active resource pack. */
final class CitizenGuiTextures {
    private static final ResourceLocation CHEST=new ResourceLocation("minecraft","textures/gui/container/generic_54.png");
    static void panel(GuiGraphics g,int x,int y,int w,int h){
        g.blitRepeating(CHEST,x+7,y+7,w-14,h-14,7,7,162,9);
        g.blit(CHEST,x,y,0,0,7,7);g.blit(CHEST,x+w-7,y,169,0,7,7);
        g.blit(CHEST,x,y+h-7,0,215,7,7);g.blit(CHEST,x+w-7,y+h-7,169,215,7,7);
        g.blitRepeating(CHEST,x+7,y,w-14,7,7,0,162,7);
        g.blitRepeating(CHEST,x+7,y+h-7,w-14,7,7,215,162,7);
        g.blitRepeating(CHEST,x,y+7,7,h-14,0,7,7,208);
        g.blitRepeating(CHEST,x+w-7,y+7,7,h-14,169,7,7,208);
    }
    static void slot(GuiGraphics g,int x,int y){g.blit(CHEST,x-1,y-1,7,17,18,18);}

    static void generatorPanel(GuiGraphics g, int x, int y) {
        // The band after the last chest row contains the plain panel and side borders.
        g.blit(CHEST, x, y, 0, 0, 176, 17);
        g.blitRepeating(CHEST, x, y + 17, 176, 36, 0, 126, 176, 6);
        g.blit(CHEST, x, y + 53, 0, 125, 176, 97);
    }
}
