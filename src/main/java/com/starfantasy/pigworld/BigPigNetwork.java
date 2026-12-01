package com.starfantasy.pigworld;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

public final class BigPigNetwork {
    public static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(PigWorldMod.id("big_pig"),()->"3","3"::equals,"3"::equals);
    public static void register() {
        CHANNEL.registerMessage(0,Feed.class,Feed::write,Feed::read,Feed::handle,Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1,Catalog.class,Catalog::write,Catalog::read,Catalog::handle,Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(2,EntryMusic.class,EntryMusic::write,EntryMusic::read,EntryMusic::handle,Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
    public record EntryMusic() {
        void write(FriendlyByteBuf buf) {}
        static EntryMusic read(FriendlyByteBuf buf) { return new EntryMusic(); }
        static void handle(EntryMusic message, Supplier<NetworkEvent.Context> supplier) {
            var ctx = supplier.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> com.starfantasy.pigworld.client.AdvancementMusic::play));
            ctx.setPacketHandled(true);
        }
    }
    public record Entry(ResourceLocation item,int count,boolean fed) { }
    public static void send(ServerPlayer player,Catalog catalog) { CHANNEL.send(PacketDistributor.PLAYER.with(()->player),catalog); }
    public record Feed(int menu,ResourceLocation item,boolean all) {
        void write(FriendlyByteBuf b) { b.writeVarInt(menu);b.writeResourceLocation(item);b.writeBoolean(all); }
        static Feed read(FriendlyByteBuf b) { return new Feed(b.readVarInt(),b.readResourceLocation(),b.readBoolean()); }
        static void handle(Feed msg,Supplier<NetworkEvent.Context> supplier) {
            var c=supplier.get();c.enqueueWork(()->{
                var p=c.getSender();
                if(p==null || !(p.containerMenu instanceof BigPigMenu m) || m.containerId!=msg.menu || !m.stillValid(p))return;
                BigPigFeeding.enqueueNearby(p,BuiltInRegistries.ITEM.get(msg.item),msg.all);
            });c.setPacketHandled(true);
        }
    }
    public record Catalog(int menu,boolean reset,boolean last,int required,boolean blocked,List<Entry> entries) {
        void write(FriendlyByteBuf b) {
            b.writeVarInt(menu);b.writeBoolean(reset);b.writeBoolean(last);b.writeVarInt(required);b.writeBoolean(blocked);b.writeVarInt(entries.size());
            for(var e:entries){b.writeResourceLocation(e.item);b.writeVarInt(e.count);b.writeBoolean(e.fed);}
        }
        static Catalog read(FriendlyByteBuf b) {
            int menu=b.readVarInt();boolean reset=b.readBoolean(),last=b.readBoolean();int required=b.readVarInt();boolean blocked=b.readBoolean();
            int n=b.readVarInt();if(n<0||n>128)throw new IllegalArgumentException("Food catalog chunk");
            var entries=new ArrayList<Entry>();for(int i=0;i<n;i++)entries.add(new Entry(b.readResourceLocation(),b.readVarInt(),b.readBoolean()));
            return new Catalog(menu,reset,last,required,blocked,entries);
        }
        static void handle(Catalog msg,Supplier<NetworkEvent.Context> supplier) {
            var c=supplier.get();c.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.starfantasy.pigworld.client.BigPigScreen.receive(msg)));c.setPacketHandled(true);
        }
    }
}
