package com.starfantasy.pigworld.pigbin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

class ShopButton extends Button {
    static final int GOLD = 0xFFFFD060, TEXT = 0xFFEFD7E7, MUTED = 0xFFD8C8D2;
    private boolean selected;
    private ItemStack icon = ItemStack.EMPTY;

    ShopButton(int x, int y, int width, int height, Component label, OnPress action) {
        super(x, y, width, height, label, action, DEFAULT_NARRATION);
    }

    ShopButton selected(boolean selected) { this.selected = selected; return this; }
    ShopButton icon(ItemStack icon) { this.icon = icon; return this; }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        boolean lit = active && (selected || isHoveredOrFocused());
        frame(g, getX(), getY(), width, height, lit ? GOLD : 0xFFC995B0,
                lit ? 0xFF806474 : 0xFF65505D, lit ? 0xFF654D5C : 0xFF4D3B47);
        if (selected) g.fill(getX() + 1, getY() + 3, getX() + 3, getY() + height - 3, GOLD);
        var font = Minecraft.getInstance().font;
        int color = !active ? 0xFF9A8F9C : lit ? GOLD : TEXT;
        if (!icon.isEmpty()) {
            g.renderItem(icon, getX() + 6, getY() + (height - 16) / 2);
            g.drawString(font, font.plainSubstrByWidth(getMessage().getString(), width - 31), getX() + 27, getY() + (height - 8) / 2, color, false);
        } else {
            String label = font.plainSubstrByWidth(getMessage().getString(), width - 6);
            g.drawString(font, label, getX() + (width - font.width(label)) / 2, getY() + (height - 8) / 2, color, false);
        }
    }

    static void frame(GuiGraphics g, int x, int y, int w, int h, int border, int top, int bottom) {
        g.fill(x + 1, y, x + w - 1, y + h, border);
        g.fill(x, y + 1, x + w, y + h - 1, border);
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, top, bottom);
        g.fill(x + 2, y + 1, x + w - 2, y + 2, 0x33E6B8CE);
    }
}
