package com.starfantasy.pigworld;

import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraftforge.common.brewing.*;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** A bounded, cached traversal of the actual brewing registry, including mod recipes.
 * Recipes start at water; the service fills the customer's three empty bottles. */
@Mod.EventBusSubscriber(modid=PigWorldMod.ID)
public final class AlchemyCatalog {
    public record Recipe(String id,ItemStack output,List<ItemStack> cost) {}
    private record Node(ItemStack stack,List<ItemStack> steps) {}
    private static Map<String,Recipe> recipes;
    public static synchronized Collection<Recipe> all(){if(recipes==null)rebuild();return List.copyOf(recipes.values());}
    public static synchronized Recipe get(String id){if(recipes==null)rebuild();return recipes.get(id);}
    @SubscribeEvent public static synchronized void stopped(ServerStoppedEvent event){recipes=null;}
    @SubscribeEvent public static synchronized void reload(OnDatapackSyncEvent event){if(event.getPlayer()==null)recipes=null;}
    private static String key(ItemStack stack){var copy=stack.copy();copy.setCount(1);return copy.save(new CompoundTag()).toString();}
    public static synchronized void rebuild(){
        var ingredients=new LinkedHashMap<String,ItemStack>();
        for(var item:ForgeRegistries.ITEMS.getValues()){
            var stack=item.getDefaultInstance();
            if(!stack.isEmpty()&&BrewingRecipeRegistry.isValidIngredient(stack))ingredients.putIfAbsent(key(stack),stack);
        }
        // Concrete Forge recipes can also declare ingredients with NBT, not just default items.
        for(var recipe:BrewingRecipeRegistry.getRecipes())if(recipe instanceof BrewingRecipe concrete)
            for(var stack:concrete.getIngredient().getItems())ingredients.putIfAbsent(key(stack),stack.copy());
        var queue=new ArrayDeque<Node>();var visited=new HashSet<String>();var found=new LinkedHashMap<String,Recipe>();
        var water=PotionUtils.setPotion(new ItemStack(Items.POTION),Potions.WATER);
        queue.add(new Node(water,List.of()));visited.add(key(water));
        while(!queue.isEmpty()&&visited.size()<2048){
            var node=queue.remove();if(node.steps.size()>=12)continue;
            for(var ingredient:ingredients.values()){
                var out=BrewingRecipeRegistry.getOutput(node.stack.copy(),ingredient.copy());
                if(out.isEmpty())continue;out=out.copy();out.setCount(1);
                if(!visited.add(key(out)))continue;
                var steps=new ArrayList<>(node.steps);steps.add(ingredient.copyWithCount(1));queue.add(new Node(out,steps));
                if(!(out.getItem() instanceof PotionItem)&&PotionUtils.getMobEffects(out).isEmpty())continue;
                if(PotionUtils.getMobEffects(out).isEmpty())continue; // Intermediate bottles stay in the recipe search.
                // Two base fuel per order; blaze powder used by the recipe itself is added below.
                var cost=new ArrayList<ItemStack>();cost.add(new ItemStack(Items.GLASS_BOTTLE,3));cost.add(new ItemStack(Items.BLAZE_POWDER,2));
                for(var step:steps)add(cost,step.copy());
                String id=UUID.nameUUIDFromBytes((key(out)+cost.toString()).getBytes(StandardCharsets.UTF_8)).toString();
                found.put(id,new Recipe(id,out,List.copyOf(cost)));
            }
        }
        recipes=found;
        com.mojang.logging.LogUtils.getLogger().info("Pig alchemist: {} recipes, {} brewing ingredients{}",found.size(),ingredients.size(),visited.size()>=2048?" (graph limit reached)":"");
    }
    static void add(List<ItemStack> list,ItemStack stack){
        for(var existing:list)if(ItemStack.isSameItemSameTags(existing,stack)&&existing.getCount()+stack.getCount()<=existing.getMaxStackSize()){
            existing.grow(stack.getCount());return;
        }
        list.add(stack);
    }
    public static boolean matches(ItemStack actual,ItemStack cost){
        return actual.is(cost.getItem())&&(!cost.hasTag()||ItemStack.isSameItemSameTags(actual,cost));
    }
}
