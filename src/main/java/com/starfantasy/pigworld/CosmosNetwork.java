package com.starfantasy.pigworld;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

public final class CosmosNetwork {
    public static final double RANGE=1024;
    private static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(PigWorldMod.id("cosmos"),()->"8","8"::equals,"8"::equals);
    public static void register(){CHANNEL.registerMessage(0,Snapshot.class,Snapshot::write,Snapshot::read,Snapshot::handle,Optional.of(NetworkDirection.PLAY_TO_CLIENT));CHANNEL.registerMessage(1,Pull.class,Pull::write,Pull::read,Pull::handle,Optional.of(NetworkDirection.PLAY_TO_CLIENT));CHANNEL.registerMessage(2,Lightning.class,Lightning::write,Lightning::read,Lightning::handle,Optional.of(NetworkDirection.PLAY_TO_CLIENT));CHANNEL.registerMessage(3,DescentTitle.class,DescentTitle::write,DescentTitle::read,DescentTitle::handle,Optional.of(NetworkDirection.PLAY_TO_CLIENT));}
    public record Snapshot(ResourceLocation dimension,UUID uuid,int entityId,long start,long sampleTick,float age,Vec3 anchor,Vec3 position,float yaw,float pitch,float beamRadius,boolean walking,boolean removed){
        void write(FriendlyByteBuf b){b.writeResourceLocation(dimension);b.writeUUID(uuid);b.writeVarInt(entityId);b.writeLong(start);b.writeLong(sampleTick);b.writeFloat(age);vector(b,anchor);vector(b,position);b.writeFloat(yaw);b.writeFloat(pitch);b.writeFloat(beamRadius);b.writeBoolean(walking);b.writeBoolean(removed);}
        static Snapshot read(FriendlyByteBuf b){return new Snapshot(b.readResourceLocation(),b.readUUID(),b.readVarInt(),b.readLong(),b.readLong(),b.readFloat(),vector(b),vector(b),b.readFloat(),b.readFloat(),b.readFloat(),b.readBoolean(),b.readBoolean());}
        static void vector(FriendlyByteBuf b,Vec3 v){b.writeDouble(v.x);b.writeDouble(v.y);b.writeDouble(v.z);}
        static Vec3 vector(FriendlyByteBuf b){return new Vec3(b.readDouble(),b.readDouble(),b.readDouble());}
        static void handle(Snapshot msg,Supplier<NetworkEvent.Context> supplier){var c=supplier.get();c.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.starfantasy.pigworld.client.CosmosArrival.receive(msg)));c.setPacketHandled(true);}
    }
    public record Pull(ResourceLocation dimension,Vec3 from,Vec3 to){
        void write(FriendlyByteBuf b){b.writeResourceLocation(dimension);Snapshot.vector(b,from);Snapshot.vector(b,to);}
        static Pull read(FriendlyByteBuf b){return new Pull(b.readResourceLocation(),Snapshot.vector(b),Snapshot.vector(b));}
        static void handle(Pull msg,Supplier<NetworkEvent.Context> supplier){var c=supplier.get();c.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.starfantasy.pigworld.client.CosmosPullMotion.receive(msg)));c.setPacketHandled(true);}
    }
    public record Lightning(ResourceLocation dimension,UUID owner,Vec3 ground,long seed){
        void write(FriendlyByteBuf b){b.writeResourceLocation(dimension);b.writeUUID(owner);Snapshot.vector(b,ground);b.writeLong(seed);}
        static Lightning read(FriendlyByteBuf b){return new Lightning(b.readResourceLocation(),b.readUUID(),Snapshot.vector(b),b.readLong());}
        static void handle(Lightning msg,Supplier<NetworkEvent.Context> supplier){var c=supplier.get();c.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.starfantasy.pigworld.client.CosmosArrival.lightning(msg)));c.setPacketHandled(true);}
    }
    public record DescentTitle(ResourceLocation dimension,UUID owner,long start){
        void write(FriendlyByteBuf b){b.writeResourceLocation(dimension);b.writeUUID(owner);b.writeLong(start);}
        static DescentTitle read(FriendlyByteBuf b){return new DescentTitle(b.readResourceLocation(),b.readUUID(),b.readLong());}
        static void handle(DescentTitle msg,Supplier<NetworkEvent.Context> supplier){var c=supplier.get();c.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.starfantasy.pigworld.client.CosmosDescentTitle.receive(msg)));c.setPacketHandled(true);}
    }
    public static void title(ServerLevel level,UUID owner){
        var packet=new DescentTitle(level.dimension().location(),owner,level.getGameTime());
        for(var player:level.players())CHANNEL.send(PacketDistributor.PLAYER.with(()->player),packet);
    }
    public static void lightning(ServerLevel level,UUID owner,Vec3 ground,long seed){
        var packet=new Lightning(level.dimension().location(),owner,ground,seed);
        // Sound reaches every player in this dimension, independently of entity/render tracking range.
        for(var player:level.players())CHANNEL.send(PacketDistributor.PLAYER.with(()->player),packet);
    }
    public static void pull(ServerPlayer player,Vec3 from,Vec3 to){CHANNEL.send(PacketDistributor.PLAYER.with(()->player),new Pull(player.level().dimension().location(),from,to));}
    public static void send(ServerLevel level,CosmosPig pig){
        if(!pig.isAlive())return;
        var packet=new Snapshot(level.dimension().location(),pig.getUUID(),pig.getId(),pig.startTick(),level.getServer().getTickCount(),pig.age(0),pig.anchor(),pig.position(),pig.getYRot(),pig.getXRot(),CosmosJudgement.beamRadius(CosmosJudgement.state(level).ticks),pig.pursuing(),false);
        for(var player:level.players())if(player.position().distanceToSqr(pig.position())<RANGE*RANGE)CHANNEL.send(PacketDistributor.PLAYER.with(()->player),packet);
    }
    public static void removed(ServerLevel level,UUID uuid){
        var packet=new Snapshot(level.dimension().location(),uuid,0,0,0,0,Vec3.ZERO,Vec3.ZERO,0,0,0,false,true);
        for(var player:level.players())CHANNEL.send(PacketDistributor.PLAYER.with(()->player),packet);
    }
    private CosmosNetwork(){}
}
