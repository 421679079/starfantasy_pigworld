package com.starfantasy.pigworld;

import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

public final class FlightNetwork {
    public static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(PigWorldMod.id("flight"),()->"2","2"::equals,"2"::equals);
    public static void register() {
        CHANNEL.registerMessage(0,Input.class,Input::write,Input::read,Input::handle,Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.messageBuilder(ToggleBallast.class, 1, NetworkDirection.PLAY_TO_SERVER)
            .encoder((packet, buffer) -> {}).decoder(buffer -> new ToggleBallast())
            .consumerMainThread((packet, context) -> {
                var player = context.get().getSender();
                if (player != null) BallastBoots.toggle(player);
            }).add();
    }

    public record ToggleBallast() {}
    public record Input(int entity,int vertical){
        void write(FriendlyByteBuf buf){buf.writeVarInt(entity);buf.writeByte(vertical);}
        static Input read(FriendlyByteBuf buf){return new Input(buf.readVarInt(),buf.readByte());}
        static void handle(Input input,Supplier<NetworkEvent.Context> supplier){
            var context=supplier.get();context.enqueueWork(()->{
                var player=context.getSender();
                if(player!=null&&player.getVehicle() instanceof FlyingPig pig&&pig.getId()==input.entity&&pig.getControllingPassenger()==player)
                    pig.setFlightInput(input.vertical);
            });context.setPacketHandled(true);
        }
    }
}
