package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.accessory.FarmingAccessories;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Block.class)
public abstract class FarmingBlockMixin {
    @Inject(method="playerDestroy",at=@At("HEAD"))
    private void farming$begin(Level level,Player player,BlockPos pos,BlockState state,BlockEntity blockEntity,ItemStack tool,CallbackInfo ci){FarmingAccessories.begin(level,pos,state,player);}
    @Inject(method="playerDestroy",at=@At("RETURN"))
    private void farming$end(Level level,Player player,BlockPos pos,BlockState state,BlockEntity blockEntity,ItemStack tool,CallbackInfo ci){FarmingAccessories.end(true);}
    @Inject(method="getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;",at=@At("RETURN"),cancellable=true)
    private static void farming$drops(BlockState state,ServerLevel level,BlockPos pos,BlockEntity blockEntity,Entity owner,ItemStack tool,CallbackInfoReturnable<List<ItemStack>> cir){
        cir.setReturnValue(FarmingAccessories.drops(state,level,pos,owner,cir.getReturnValue()));
    }
    @ModifyVariable(method="popResource(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)V",at=@At("HEAD"),argsOnly=true)
    private static ItemStack farming$direct(ItemStack stack,Level level,BlockPos pos,ItemStack original){return FarmingAccessories.directDrop(level,pos,stack);}
}
