package com.starfantasy.pigworld;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraftforge.registries.ForgeRegistries;
/** A single owned book; the mouth item is only its visual copy. */
public final class ZhugeliangWork {
    public static final int DURATION=1200;
    private static final int[][] WEIGHTS={{100,0,0,0},{75,25,0,0},{55,35,10,0},{40,35,20,5},{25,35,25,15}};
    private ItemStack book=ItemStack.EMPTY;
    private int ticks,level=1;
    private UUID customer;
    public boolean busy(){return !book.isEmpty();}
    public boolean pending(){return book.is(Items.WRITABLE_BOOK);}
    public int progress(){return ticks;}
    public UUID customer(){return customer;}
    public ItemStack display(){return book.copy();}
    public static List<Enchantment> candidates(){return ForgeRegistries.ENCHANTMENTS.getValues().stream().filter(e->e.getMaxLevel()>=1&&e.isDiscoverable()&&e.isAllowedOnBooks()&&!PigWorldConfig.ZHUGELIANG_BLACKLIST.get().contains(ForgeRegistries.ENCHANTMENTS.getKey(e).toString())).toList();}
    public static Enchantment roll(int level,RandomSource random){
        var pools=new ArrayList<List<Enchantment>>();for(int i=0;i<4;i++)pools.add(new ArrayList<>());
        for(var e:candidates())pools.get(e.getRarity().ordinal()).add(e);
        int[] weights=WEIGHTS[Math.max(0,Math.min(4,level-1))];int total=0;
        for(int i=0;i<4;i++)if(!pools.get(i).isEmpty())total+=weights[i];if(total==0)return null;
        int pick=random.nextInt(total);for(int i=0;i<4;i++){if(pools.get(i).isEmpty())continue;pick-=weights[i];if(pick<0)return pools.get(i).get(random.nextInt(pools.get(i).size()));}return null;
    }
    public boolean submit(ItemStack held,UUID player,int careerLevel){if(busy()||!held.is(Items.WRITABLE_BOOK))return false;book=held.split(1);customer=player;level=careerLevel;ticks=0;return true;}
    public boolean tick(RandomSource random){if(!pending())return false;if(ticks<DURATION)ticks++;if(ticks<DURATION)return false;
        var enchantment=roll(level,random);if(enchantment==null)return false;
        book=EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment,enchantment.getMaxLevel()));return true;
    }
    public ItemStack take(){var result=book;book=ItemStack.EMPTY;ticks=0;customer=null;level=1;return result;}
    public CompoundTag save(){var t=new CompoundTag();t.put("Book",book.save(new CompoundTag()));t.putInt("Ticks",ticks);t.putInt("Level",level);if(customer!=null)t.putUUID("Customer",customer);return t;}
    public void load(CompoundTag t){book=ItemStack.of(t.getCompound("Book"));if(!book.isEmpty())book.setCount(1);ticks=Math.max(0,Math.min(DURATION,t.getInt("Ticks")));level=Math.max(1,Math.min(5,t.getInt("Level")));customer=t.hasUUID("Customer")?t.getUUID("Customer"):null;}
}
