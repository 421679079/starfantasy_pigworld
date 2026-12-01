package com.starfantasy.pigworld;

import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;

/** Server-owned escrow. Displayed mouth items are only a view of this state. */
public final class AlchemyWork {
    public static final int LIMIT=64,DURATION=200;
    private static final class Order {
        final ItemStack output;final List<ItemStack> inputs;int ticks;
        Order(ItemStack output,List<ItemStack> inputs){this.output=output;this.inputs=inputs;}
    }
    private final ArrayDeque<Order> pending=new ArrayDeque<>();
    private final List<ItemStack> ready=new ArrayList<>();
    private UUID customer;
    private int completed;
    public int pending(){return pending.size();}
    public int completed(){return completed;}
    public int progress(){return pending.isEmpty()?0:pending.peek().ticks;}
    public UUID customer(){return customer;}
    public boolean busy(){return !pending.isEmpty()||completed>0;}
    public boolean accepts(Player player){return !busy()||player.getUUID().equals(customer);}
    public ItemStack display(){return !pending.isEmpty()?new ItemStack(Items.GLASS_BOTTLE):ready.isEmpty()?ItemStack.EMPTY:ready.get(0).copyWithCount(1);}
    public boolean submit(Player player,AlchemyCatalog.Recipe recipe,int count){
        if(recipe==null||count<1||count>LIMIT||pending.size()+completed+count>LIMIT||!accepts(player))return false;
        if(player.isCreative()){
            // Free creative orders own no inputs, so cancellation cannot mint refund materials.
            for(int n=0;n<count;n++)pending.add(new Order(recipe.output().copyWithCount(1),List.of()));
            customer=player.getUUID();return true;
        }
        var inventory=player.getInventory();var simulated=new ArrayList<ItemStack>();
        // Inventory slots 0-35 are the hotbar and main inventory.
        for(int i=0;i<36;i++)simulated.add(inventory.getItem(i).copy());simulated.add(player.getOffhandItem().copy());
        var staged=new ArrayList<Order>();
        for(int n=0;n<count;n++){
            var escrow=new ArrayList<ItemStack>();
            for(var cost:recipe.cost()){
                int remaining=cost.getCount();
                for(var stack:simulated)if(AlchemyCatalog.matches(stack,cost)){
                    int take=Math.min(remaining,stack.getCount());if(take>0)AlchemyCatalog.add(escrow,stack.split(take));remaining-=take;if(remaining==0)break;
                }
                if(remaining!=0)return false;
            }
            staged.add(new Order(recipe.output().copyWithCount(1),escrow));
        }
        // Commit only after all orders have their ingredients.
        for(int i=0;i<36;i++)inventory.setItem(i,simulated.get(i));inventory.setItem(40,simulated.get(36));inventory.setChanged();
        pending.addAll(staged);customer=player.getUUID();return true;
    }
    public boolean tick(){return tick(DURATION);}
    public boolean tick(int duration){
        if(pending.isEmpty())return false;
        var order=pending.peek();if(++order.ticks<duration)return false;
        pending.remove();completed++;
        for(int i=0;i<3;i++)AlchemyCatalog.add(ready,order.output.copyWithCount(1));
        for(var input:order.inputs)if(input.hasCraftingRemainingItem()){
            for(int i=0;i<input.getCount();i++)AlchemyCatalog.add(ready,input.copyWithCount(1).getCraftingRemainingItem());
        }
        return true;
    }
    public List<ItemStack> materials(){var items=new ArrayList<ItemStack>();for(var order:pending)for(var input:order.inputs)AlchemyCatalog.add(items,input.copy());return items;}
    public List<ItemStack> products(){return ready.stream().map(ItemStack::copy).toList();}
    /** Detach ownership before callers give/drop items, including on death and job change. */
    public List<ItemStack> take(){
        var items=new ArrayList<ItemStack>(ready);ready.clear();
        for(var order:pending)for(var input:order.inputs)AlchemyCatalog.add(items,input);
        pending.clear();customer=null;completed=0;return items;
    }
    private static ListTag stacks(List<ItemStack> items){var list=new ListTag();for(var item:items)if(!item.isEmpty())list.add(item.save(new CompoundTag()));return list;}
    private static List<ItemStack> stacks(ListTag list){var items=new ArrayList<ItemStack>();for(var tag:list){var item=ItemStack.of((CompoundTag)tag);if(!item.isEmpty())items.add(item);}return items;}
    public CompoundTag save(){
        var tag=new CompoundTag();if(customer!=null)tag.putUUID("Customer",customer);tag.putInt("Completed",completed);tag.put("Ready",stacks(ready));
        var orders=new ListTag();for(var order:pending){var data=new CompoundTag();data.put("Output",order.output.save(new CompoundTag()));data.put("Inputs",stacks(order.inputs));data.putInt("Ticks",order.ticks);orders.add(data);}tag.put("Orders",orders);return tag;
    }
    public void load(CompoundTag tag){
        pending.clear();ready.clear();customer=tag.hasUUID("Customer")?tag.getUUID("Customer"):null;completed=Math.max(0,tag.getInt("Completed"));ready.addAll(stacks(tag.getList("Ready",10)));
        for(var element:tag.getList("Orders",10)){var data=(CompoundTag)element;var order=new Order(ItemStack.of(data.getCompound("Output")),stacks(data.getList("Inputs",10)));order.ticks=Math.max(0,Math.min(DURATION-1,data.getInt("Ticks")));pending.add(order);}
    }
}
