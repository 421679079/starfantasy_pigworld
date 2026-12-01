package com.starfantasy.pigworld.pigbin.client;

import com.starfantasy.pigworld.pigbin.network.GachaResultPacket;
import net.minecraft.client.Minecraft;

public final class GachaClientPacketHandler {
    private GachaClientPacketHandler() {
    }

    public static void handle(GachaResultPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof BigPigBinGachaScreen screen && screen.pos().equals(packet.pos())) {
            screen.playResults(packet.results(), packet.highestPityRarity());
        }
    }
}
