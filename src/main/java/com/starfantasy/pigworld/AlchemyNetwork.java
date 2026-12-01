package com.starfantasy.pigworld;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

public final class AlchemyNetwork {
    public static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(PigWorldMod.id("alchemy"),()->"1","1"::equals,"1"::equals);
    public static void register(){
        CHANNEL.registerMessage(0,Submit.class,Submit::write,Submit::read,Submit::handle,Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1,Catalog.class,Catalog::write,Catalog::read,Catalog::handle,Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
    public static void sendCatalog(ServerPlayer player){
        if(!(player.containerMenu instanceof AlchemyMenu menu))return;
        var recipes=new ArrayList<>(AlchemyCatalog.all());
        if(recipes.isEmpty())CHANNEL.send(PacketDistributor.PLAYER.with(()->player),new Catalog(menu.containerId,true,List.of()));
        for(int i=0;i<recipes.size();i+=24)CHANNEL.send(PacketDistributor.PLAYER.with(()->player),new Catalog(menu.containerId,i==0,recipes.subList(i,Math.min(i+24,recipes.size()))));
    }
    public record Submit(int menu,String recipe,int count){
        void write(FriendlyByteBuf b){b.writeVarInt(menu);b.writeUtf(recipe,64);b.writeVarInt(count);}
        static Submit read(FriendlyByteBuf b){return new Submit(b.readVarInt(),b.readUtf(64),b.readVarInt());}
        static void handle(Submit message,Supplier<NetworkEvent.Context> supplier){
            var context=supplier.get();context.enqueueWork(()->{
                var player=context.getSender();
                if(player==null||!(player.containerMenu instanceof AlchemyMenu menu)||menu.containerId!=message.menu||!menu.stillValid(player))return;
                boolean success=menu.citizen().commission(player,message.recipe,message.count);
                // The offhand is not a slot in this menu; synchronize it explicitly after escrow.
                if(success)player.connection.send(new net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket(-2,0,40,player.getOffhandItem()));
                player.displayClientMessage(Component.translatable("alchemy.starfantasy_pigworld."+(success?"accepted":"rejected")),true);menu.broadcastChanges();
                if(success)player.closeContainer();
            });context.setPacketHandled(true);
        }
    }
    public record Catalog(int menu,boolean reset,List<AlchemyCatalog.Recipe> recipes){
        void write(FriendlyByteBuf b){b.writeVarInt(menu);b.writeBoolean(reset);b.writeVarInt(recipes.size());for(var recipe:recipes){b.writeUtf(recipe.id(),64);b.writeItem(recipe.output());b.writeVarInt(recipe.cost().size());for(var item:recipe.cost())b.writeItem(item);}}
        static Catalog read(FriendlyByteBuf b){
            int menu=b.readVarInt();boolean reset=b.readBoolean();int count=b.readVarInt();if(count<0||count>24)throw new IllegalArgumentException("Catalog chunk size");
            var recipes=new ArrayList<AlchemyCatalog.Recipe>();for(int i=0;i<count;i++){String id=b.readUtf(64);var output=b.readItem();int size=b.readVarInt();if(size<0||size>16)throw new IllegalArgumentException("Alchemy cost size");var cost=new ArrayList<ItemStack>();for(int j=0;j<size;j++)cost.add(b.readItem());recipes.add(new AlchemyCatalog.Recipe(id,output,cost));}return new Catalog(menu,reset,recipes);
        }
        static void handle(Catalog message,Supplier<NetworkEvent.Context> supplier){
            var context=supplier.get();context.enqueueWork(()->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.starfantasy.pigworld.client.AlchemyScreen.receive(message)));context.setPacketHandled(true);
        }
    }
}
