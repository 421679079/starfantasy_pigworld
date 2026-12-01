package com.starfantasy.pigworld;

import java.util.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

public final class AlchemyMenu extends AbstractContainerMenu implements VillagerMenus.CitizenMenu {
    private final PigVillager pig;
    private final ContainerData data;
    public final List<AlchemyCatalog.Recipe> recipes=new ArrayList<>(); // Client display only; never trusted by the server.
    public AlchemyMenu(int id,Inventory inventory,PigVillager pig){
        super(VillagerMenus.ALCHEMY.get(),id);this.pig=pig;
        data=pig==null?new SimpleContainerData(4):new ContainerData(){
            public int get(int index){return switch(index){case 0->pig.alchemy.pending();case 1->pig.alchemy.completed();case 2->pig.alchemy.progress();case 3->pig.canCommission(inventory.player)?1:0;default->0;};}
            public void set(int index,int value){}public int getCount(){return 4;}
        };addDataSlots(data);
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inventory,col+row*9+9,79+col*18,156+row*18));
        for(int col=0;col<9;col++)addSlot(new Slot(inventory,col,79+col*18,214));
    }
    public PigVillager citizen(){return pig;}
    public int pending(){return data.get(0);}public int completed(){return data.get(1);}public int progress(){return data.get(2);}public boolean accepts(){return data.get(3)==1;}
    @Override public boolean stillValid(Player player){return pig!=null&&pig.serviceValid(player,VillagerProfession.CLERIC);}
    @Override public ItemStack quickMoveStack(Player player,int index){
        if(index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem())return ItemStack.EMPTY;
        var stack=slot.getItem();var original=stack.copy();if(!moveItemStackTo(stack,index<27?27:0,index<27?36:27,false))return ItemStack.EMPTY;
        if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return original;
    }
}
