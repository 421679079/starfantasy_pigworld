package com.starfantasy.pigworld.compat.jade;

import com.starfantasy.pigworld.*;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import snownee.jade.api.*;
import snownee.jade.api.view.*;

@WailaPlugin
public final class CitizenJadePlugin implements IWailaPlugin {
    public static final ResourceLocation INFO=PigWorldMod.id("citizen_info"),STORAGE=PigWorldMod.id("citizen_inventory");
    @Override public void register(IWailaCommonRegistration registration){
        registration.registerEntityDataProvider(State.INSTANCE,PigVillager.class);
        registration.registerItemStorage(Stock.INSTANCE,PigVillager.class);
    }
    @Override public void registerClient(IWailaClientRegistration registration){
        registration.registerEntityComponent(CitizenJadeClient.Info.INSTANCE,PigVillager.class);
        registration.registerItemStorageClient(CitizenJadeClient.Stock.INSTANCE);
    }
    public enum State implements IServerDataProvider<EntityAccessor> {
        INSTANCE;
        public ResourceLocation getUid(){return INFO;}
        public void appendServerData(CompoundTag tag,EntityAccessor accessor){tag.put("PigCitizen",snapshot((PigVillager)accessor.getEntity()));}
    }
    public static CompoundTag snapshot(PigVillager pig){
        var tag=new CompoundTag();tag.putInt("Xp",pig.careerXp());tag.putString("Role",pig.profession().name());
        switch(pig.profession()){
            case ALCHEMIST->{if(pig.alchemist.busy()){
                tag.put("Input",pig.alchemist.input().save(new CompoundTag()));tag.putInt("Ready",pig.alchemist.completed());
                tag.putInt("Progress",pig.alchemist.progress());tag.putInt("Duration",AlchemistWork.DURATION);
            }}
            case STRATEGIST->{if(pig.zhugeliang.busy()){tag.putInt("Progress",pig.zhugeliang.progress());tag.putInt("Duration",ZhugeliangWork.DURATION);tag.putBoolean("Pending",pig.zhugeliang.pending());tag.put("Book",pig.zhugeliang.display().save(new CompoundTag()));}}
            case FURNACE->{
                var items=new ListTag();for(int i=0;i<3;i++)items.add(pig.furnace.getItem(i).save(new CompoundTag()));tag.put("Furnace",items);
                tag.putInt("Progress",pig.furnace.data.get(2));tag.putInt("Duration",pig.furnace.data.get(3));
            }
            case LEATHERWORKER->{tag.put("Input",pig.leatherRemaining().save(new CompoundTag()));tag.putInt("Ready",pig.leatherCompleted());tag.putInt("Progress",pig.leatherProgress());tag.putInt("Duration",pig.leatherDuration());}
            case CLERIC->{if(pig.alchemy.pending()>0)tag.putInt("Remaining",Math.max(0,pig.alchemyDuration()-pig.alchemy.progress()));}
            case REPAIRER->{var item=pig.getMainHandItem();if(!item.isEmpty()){tag.putInt("Durability",item.getMaxDamage()-item.getDamageValue());tag.putInt("MaxDurability",item.getMaxDamage());}}
            default->{}
        }
        return tag;
    }
    public enum Stock implements IServerExtensionProvider<PigVillager,ItemStack> {
        INSTANCE;
        public ResourceLocation getUid(){return STORAGE;}
        public List<ViewGroup<ItemStack>> getGroups(ServerPlayer player,ServerLevel level,PigVillager pig,boolean details){return inventory(pig);}
    }
    private static ViewGroup<ItemStack> group(List<ItemStack> items,String id){
        // Tooltip counts can exceed an item's stack limit (e.g. three identical potions).
        var compact=new ArrayList<ItemStack>();
        for(var item:items){
            if(item.isEmpty())continue;var same=compact.stream().filter(s->ItemStack.isSameItemSameTags(s,item)).findFirst();
            if(same.isPresent())same.get().grow(item.getCount());else if(compact.size()<54)compact.add(item.copy());
        }
        var group=new ViewGroup<ItemStack>(compact);group.id=id;return group;
    }
    public static List<ViewGroup<ItemStack>> inventory(PigVillager pig){
        if(pig.profession().backpack()){
            var items=new ArrayList<ItemStack>();for(int i=0;i<pig.backpack.getContainerSize();i++)items.add(pig.backpack.getItem(i));return List.of(group(items,"backpack"));
        }
        if(pig.profession()==VillagerProfession.STRATEGIST)return List.of(group(List.of(pig.zhugeliang.display()),"zhugeliang"));
        if(pig.profession()==VillagerProfession.REPAIRER)return List.of(group(List.of(pig.getMainHandItem()),"repair"));
        if(pig.profession()==VillagerProfession.CLERIC){
            var groups=new ArrayList<ViewGroup<ItemStack>>();var materials=pig.alchemy.materials();var products=pig.alchemy.products();
            if(!materials.isEmpty())groups.add(group(materials,"materials"));if(!products.isEmpty())groups.add(group(products,"products"));return groups;
        }
        return List.of();
    }
}
