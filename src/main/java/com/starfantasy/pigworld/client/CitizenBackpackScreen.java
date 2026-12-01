package com.starfantasy.pigworld.client;

import com.starfantasy.pigworld.VillagerMenus;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.network.chat.Component;

public final class CitizenBackpackScreen extends AbstractContainerScreen<VillagerMenus.Backpack> {
    public CitizenBackpackScreen(VillagerMenus.Backpack menu,Inventory inv,Component title){super(menu,inv,title);imageHeight=158+(menu.bagRows-2)*18;inventoryLabelY=64+(menu.bagRows-2)*18;}
    @Override protected void renderBg(GuiGraphics g,float partial,int x,int y){
        CitizenGuiTextures.panel(g,leftPos,topPos,imageWidth,imageHeight);
        for(var slot:menu.slots)CitizenGuiTextures.slot(g,leftPos+slot.x,topPos+slot.y);
    }
    @Override public void render(GuiGraphics g,int x,int y,float partial){renderBackground(g);super.render(g,x,y,partial);renderTooltip(g,x,y);}
}
