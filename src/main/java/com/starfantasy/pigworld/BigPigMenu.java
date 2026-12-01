package com.starfantasy.pigworld;

import java.util.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.*;

public final class BigPigMenu extends AbstractContainerMenu {
    private final List<Item> foods;
    private final Player viewer;
    private List<BigPigNetwork.Entry> previous=List.of();
    private int ticks, previousRequired=-1;
    private boolean previousBlocked;
    public final List<BigPigNetwork.Entry> entries=new ArrayList<>();
    public int required=20;
    public boolean blocked, ready;
    public BigPigMenu(int id,Inventory inventory) {
        super(VillagerMenus.BIG_PIG.get(),id);this.viewer=inventory.player;
        foods=inventory.player instanceof ServerPlayer?BigPigFeeding.foods(inventory.player):List.of();
    }
    @Override public boolean stillValid(Player player) { return player==viewer && player.isAlive(); }
    @Override public ItemStack quickMoveStack(Player player,int index) { return ItemStack.EMPTY; }
    @Override public void broadcastChanges() {
        super.broadcastChanges();
        if(++ticks%4==0 && viewer instanceof ServerPlayer player && player.containerMenu==this)sync(player,false);
    }
    public void sync(ServerPlayer player,boolean force) {
        var counts=new HashMap<Item,Integer>();
        for(int slot:BigPigFeeding.inventorySlots()) { var stack=player.getInventory().getItem(slot);if(!stack.isEmpty())counts.merge(stack.getItem(),stack.getCount(),Integer::sum); }
        var fed=BigPigFeeding.fed(player);var snapshot=new ArrayList<BigPigNetwork.Entry>();
        for(var item:foods){var id=BuiltInRegistries.ITEM.getKey(item);snapshot.add(new BigPigNetwork.Entry(id,counts.getOrDefault(item,0),fed.contains(id.toString())));}
        int target=BigPigConfig.FOODS.get();boolean denied=BigPigFeeding.blocked(player);
        if(!force && snapshot.equals(previous) && target==previousRequired && denied==previousBlocked)return;
        previous=List.copyOf(snapshot);previousRequired=target;previousBlocked=denied;
        if(snapshot.isEmpty())BigPigNetwork.send(player,new BigPigNetwork.Catalog(containerId,true,true,target,denied,List.of()));
        for(int i=0;i<snapshot.size();i+=128)BigPigNetwork.send(player,new BigPigNetwork.Catalog(containerId,i==0,i+128>=snapshot.size(),target,denied,snapshot.subList(i,Math.min(snapshot.size(),i+128))));
    }
}
