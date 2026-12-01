package com.starfantasy.pigworld.accessory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.util.FakePlayer;

public final class SmeltingAccessories {
    public static List<ItemStack> drops(BlockState state,ServerLevel level,BlockPos pos,BlockEntity blockEntity,Entity owner,ItemStack tool){
        var original=Block.getDrops(state,level,pos,blockEntity,owner,tool);
        if(!state.is(Tags.Blocks.ORES)||!(owner instanceof ServerPlayer player)||player instanceof FakePlayer
            ||!player.isAlive()||player.isCreative()||player.isSpectator()||!AccessoryEvents.hasHarvestEffect(player,AccessoryType.FURNACE_MANTLE))return original;
        var result=new ArrayList<ItemStack>();
        for(var input:original){
            if(input.isEmpty()){result.add(input);continue;}
            var container=new SimpleContainer(input.copyWithCount(1));
            Optional<? extends AbstractCookingRecipe> recipe=level.getRecipeManager().getRecipeFor(RecipeType.SMELTING,container,level);
            if(recipe.isEmpty())recipe=level.getRecipeManager().getRecipeFor(RecipeType.BLASTING,container,level);
            var cooked=recipe.isEmpty()?ItemStack.EMPTY:recipe.get().assemble(container,level.registryAccess());
            if(cooked.isEmpty()){result.add(input);continue;}
            long remaining=(long)input.getCount()*cooked.getCount();int max=Math.max(1,cooked.getMaxStackSize());
            while(remaining>0){int count=(int)Math.min(max,remaining);result.add(cooked.copyWithCount(count));remaining-=count;}
        }
        return result;
    }
    private SmeltingAccessories(){}
}
