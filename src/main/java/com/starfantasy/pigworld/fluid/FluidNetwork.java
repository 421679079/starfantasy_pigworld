package com.starfantasy.pigworld.fluid;

import com.starfantasy.pigworld.PigWorldMod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class FluidNetwork {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        PigWorldMod.id("fluid_toggle"), () -> "1", "1"::equals, "1"::equals);

    private record Toggle() {}

    public static void register() {
        CHANNEL.messageBuilder(Toggle.class, 0, NetworkDirection.PLAY_TO_SERVER)
            .encoder((packet, buffer) -> {}).decoder(buffer -> new Toggle())
            .consumerMainThread((packet, context) -> {
                var player = context.get().getSender();
                if (player != null) FluidRepulsion.toggle(player);
            }).add();
    }

    public static void toggle() { CHANNEL.sendToServer(new Toggle()); }
    private FluidNetwork() {}
}
