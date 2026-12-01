package com.starfantasy.pigworld.compat.jade;

import com.starfantasy.pigworld.*;
import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec2;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.*;
import snownee.jade.api.view.*;

public final class CitizenJadeClient {
    public enum Info implements IEntityComponentProvider {
        INSTANCE;
        public ResourceLocation getUid(){return CitizenJadePlugin.INFO;}
        public int getDefaultPriority(){return 100;}
        public void appendTooltip(ITooltip tip,EntityAccessor accessor,IPluginConfig config){
            if(!accessor.getServerData().contains("PigCitizen"))return;
            var data=accessor.getServerData().getCompound("PigCitizen");int xp=data.getInt("Xp"),level=CitizenLevels.level(xp);
            var label=Component.translatable("level.starfantasy_pigworld."+level);
            tip.add(Component.translatable("jade.starfantasy_pigworld.level",label));
            var helper=tip.getElementHelper();
            switch(VillagerProfession.parse(data.getString("Role"))){
                case ALCHEMIST->{if(data.contains("Input")){
                    var input=ItemStack.of(data.getCompound("Input"));int count=data.getInt("Ready");
                    tip.add(List.of(helper.item(input),new Arrow(data.getInt("Progress"),data.getInt("Duration")),
                            helper.item(new ItemStack(Items.RAW_GOLD),1,count>0?Integer.toString(count):"?")));
                    if(!input.isEmpty())tip.add(Component.translatable("jade.starfantasy_pigworld.countdown",Math.max(0,(data.getInt("Duration")-data.getInt("Progress")+19)/20)));
                }}
                case STRATEGIST->{if(data.contains("Book")){
                    var book=ItemStack.of(data.getCompound("Book"));
                    tip.add(List.of(helper.item(data.getBoolean("Pending")?book:ItemStack.EMPTY),new Arrow(data.getInt("Progress"),data.getInt("Duration")),helper.item(data.getBoolean("Pending")?new ItemStack(Items.ENCHANTED_BOOK):book)));
                    if(data.getBoolean("Pending"))tip.add(Component.translatable("jade.starfantasy_pigworld.countdown",Math.max(0,(data.getInt("Duration")-data.getInt("Progress")+19)/20)));
                }}
                case FURNACE->{
                    var items=data.getList("Furnace",10);if(items.size()!=3)return;
                    if(items.stream().allMatch(t->ItemStack.of((net.minecraft.nbt.CompoundTag)t).isEmpty()))return;
                    tip.add(List.of(helper.item(ItemStack.of(items.getCompound(0))),helper.item(ItemStack.of(items.getCompound(1))),new Arrow(data.getInt("Progress"),data.getInt("Duration")),helper.item(ItemStack.of(items.getCompound(2)))));
                }
                case LEATHERWORKER->{
                    var input=ItemStack.of(data.getCompound("Input"));int count=data.getInt("Ready");
                    if(!input.isEmpty()||count>0)tip.add(List.of(helper.item(input),new Arrow(data.getInt("Progress"),data.getInt("Duration")),helper.item(count>0?new ItemStack(Items.LEATHER,count):ItemStack.EMPTY,1,count>0?Integer.toString(count):null)));
                }
                case CLERIC->{if(data.contains("Remaining"))tip.add(Component.translatable("jade.starfantasy_pigworld.countdown",(data.getInt("Remaining")+19)/20));}
                case REPAIRER->{if(data.contains("Durability"))tip.add(Component.translatable("jade.starfantasy_pigworld.durability",data.getInt("Durability"),data.getInt("MaxDurability")));}
                default->{}
            }
        }
    }
    public enum Stock implements IClientExtensionProvider<ItemStack,ItemView> {
        INSTANCE;
        public ResourceLocation getUid(){return CitizenJadePlugin.STORAGE;}
        public List<ClientViewGroup<ItemView>> getClientGroups(Accessor<?> accessor,List<ViewGroup<ItemStack>> groups){
            return ClientViewGroup.map(groups,item->new ItemView(item,item.getCount()==1?"":Integer.toString(item.getCount())),(server,client)->{
                if("materials".equals(server.id)||"products".equals(server.id))client.title=Component.translatable("jade.starfantasy_pigworld."+server.id);
            });
        }
    }
    /** Same transparent sprite as Jade's native furnace arrow. */
    public static final class Arrow extends Element {
        private static final ResourceLocation TEXTURE=new ResourceLocation("jade","textures/sprites.png");
        private final float fraction;
        public Arrow(int progress,int total){fraction=Mth.clamp(progress/(float)Math.max(1,total),0,1);}
        public Vec2 getSize(){return new Vec2(26,16);}
        public void render(GuiGraphics g,float x,float y,float maxX,float maxY){
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            g.blit(TEXTURE,(int)x+2,(int)y,0,16,22,16);
            if(fraction>0)g.blit(TEXTURE,(int)x+2,(int)y,0,0,(int)(fraction*22)+1,16);
        }
    }
}
