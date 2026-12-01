package com.starfantasy.pigworld.pigbin.client;

import net.minecraft.network.chat.Component;

public final class TexturedButton extends ShopButton {
    public TexturedButton(int x, int y, int width, int height, Component message, OnPress onPress) {
        super(x, y, width, height, message, onPress);
    }
}
