package com.starfantasy.pigworld;

import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;

/** One owned stone or a completed quantity; mouth stacks are display copies only. */
public final class AlchemistWork {
    public static final int DURATION=1200;
    public static final TagKey<Item> STONE=TagKey.create(Registries.ITEM,new ResourceLocation("forge","stone"));
    private ItemStack input=ItemStack.EMPTY;
    private int ticks,limit=20,gold;
    private UUID customer;
    public boolean busy(){return pending()||gold>0;}
    public boolean pending(){return !input.isEmpty();}
    public int progress(){return ticks;}
    public int completed(){return gold;}
    public UUID customer(){return customer;}
    public ItemStack input(){return input.copy();}
    public ItemStack display(){return pending()?input.copy():gold>0?new ItemStack(Items.RAW_GOLD):ItemStack.EMPTY;}
    public boolean submit(ItemStack held,UUID player,int level){
        if(busy()||!held.is(STONE))return false;
        input=held.split(1);customer=player;ticks=0;
        limit=PigWorldConfig.ALCHEMIST_MAX_GOLD.get()*Math.max(1,Math.min(5,level));return true;
    }
    public boolean tick(RandomSource random){
        if(!pending())return false;
        if(++ticks<DURATION)return false;
        gold=1+random.nextInt(limit);input=ItemStack.EMPTY;return true;
    }
    public List<ItemStack> take(){
        var items=new ArrayList<ItemStack>();
        if(pending())items.add(input);
        while(gold>0){int count=Math.min(gold,Items.RAW_GOLD.getMaxStackSize());items.add(new ItemStack(Items.RAW_GOLD,count));gold-=count;}
        input=ItemStack.EMPTY;ticks=0;customer=null;limit=20;return items;
    }
    public CompoundTag save(){
        var tag=new CompoundTag();tag.put("Input",input.save(new CompoundTag()));tag.putInt("Ticks",ticks);
        tag.putInt("Limit",limit);tag.putInt("Gold",gold);if(customer!=null)tag.putUUID("Customer",customer);return tag;
    }
    public void load(CompoundTag tag){
        input=ItemStack.of(tag.getCompound("Input"));if(!input.isEmpty())input.setCount(1);
        ticks=Math.max(0,Math.min(DURATION,tag.getInt("Ticks")));limit=Math.max(1,Math.min(50000,tag.getInt("Limit")));
        gold=input.isEmpty()?Math.max(0,Math.min(50000,tag.getInt("Gold"))):0;
        customer=tag.hasUUID("Customer")?tag.getUUID("Customer"):null;
    }
}
