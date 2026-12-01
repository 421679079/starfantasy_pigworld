package com.starfantasy.pigworld.accessory;

import com.starfantasy.pigworld.PigWorldMod;
import com.starfantasy.pigworld.config.ItemConfig;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=PigWorldMod.ID)
public final class FarmingAccessories {
    public static final int RING_COOLDOWN=20, HAT_COOLDOWN=100, GROWTH_RADIUS=4;
    private static final TagKey<Item> SEEDS=TagKey.create(Registries.ITEM,new ResourceLocation("forge","seeds"));
    private static final ThreadLocal<ArrayDeque<Harvest>> HARVESTS=ThreadLocal.withInitial(ArrayDeque::new);

    private static final class Harvest {
        final Level level;final BlockPos pos;final BlockState original;final Player player;final boolean active;
        boolean processed,produced;
        Harvest(Level level,BlockPos pos,BlockState original,Player player){
            this.level=level;this.pos=pos.immutable();this.original=original;this.player=player;
            active=level instanceof ServerLevel&&player instanceof ServerPlayer&&!(player instanceof FakePlayer)
                &&!player.isCreative()&&!player.isSpectator()&&mature(original)
                &&level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)
                &&(AccessoryEvents.hasHarvestEffect(player,AccessoryType.HARVEST_GLOVES)||AccessoryEvents.equipped(player,AccessoryType.TILLING_RING));
        }
        boolean matches(Level level,BlockPos pos){return this.level==level&&this.pos.equals(pos);}
    }

    public static void begin(Level level,BlockPos pos,BlockState state,Player player){
        var stack=HARVESTS.get();var parent=stack.peek();
        // GameMode -> Block.playerDestroy and nested right-click paths share one settlement.
        stack.push(parent!=null&&parent.matches(level,pos)&&parent.player==player ? parent : new Harvest(level,pos,state,player));
    }
    public static void end(boolean success){
        var stack=HARVESTS.get();if(stack.isEmpty())return;
        var harvest=stack.pop();if(stack.contains(harvest))return;
        if(stack.isEmpty())HARVESTS.remove();
        if(!success||!harvest.active||!harvest.produced||harvest.level.getBlockState(harvest.pos).equals(harvest.original))return;
        var player=(ServerPlayer)harvest.player;var ring=AccessoryItems.get(AccessoryType.TILLING_RING);
        if(AccessoryEvents.hasHarvestEffect(player,AccessoryType.TILLING_RING)&&!player.getCooldowns().isOnCooldown(ring)){
            player.giveExperiencePoints(rollExperience(player));
            player.getCooldowns().addCooldown(ring,RING_COOLDOWN);
        }
    }

    public static List<ItemStack> drops(BlockState state,ServerLevel level,BlockPos pos,Entity owner,List<ItemStack> original){
        var harvest=HARVESTS.get().peek();
        if(harvest==null||!harvest.active||harvest.processed||!harvest.matches(level,pos)||owner!=harvest.player||!state.equals(harvest.original))return original;
        harvest.processed=true;harvest.produced=original.stream().anyMatch(stack->!stack.isEmpty());
        var produce=original.stream().filter(stack->!stack.isEmpty()&&!seed(stack)).max(Comparator.comparingInt(ItemStack::getCount));
        if(produce.isEmpty())return original;
        int bonus=rollProduce(harvest.player);if(bonus==0)return original;
        var result = new ArrayList<>(original);
        var crop = produce.get();
        while (bonus > 0) {
            int count = Math.min(bonus, crop.getMaxStackSize());
            result.add(crop.copyWithCount(count));
            bonus -= count;
        }
        return result;
    }

    /** Vanilla berries and mod crops which directly pop their harvest rather than generate a loot list. */
    public static ItemStack directDrop(Level level,BlockPos pos,ItemStack original){
        var harvest=HARVESTS.get().peek();
        if(harvest==null||!harvest.active||harvest.processed||!harvest.matches(level,pos)||original.isEmpty())return original;
        harvest.produced=true;if(seed(original))return original;
        harvest.processed=true;int bonus=rollProduce(harvest.player);
        if (bonus == 0) return original;
        int count = original.getCount() + bonus;
        while (count > original.getMaxStackSize()) {
            // processed is already set, so splitting a native harvest never rolls again.
            Block.popResource(level, pos, original.copyWithCount(original.getMaxStackSize()));
            count -= original.getMaxStackSize();
        }
        return original.copyWithCount(count);
    }
    private static boolean seed(ItemStack stack){
        return stack.is(SEEDS)||stack.is(Items.WHEAT_SEEDS)||stack.is(Items.BEETROOT_SEEDS)
            ||stack.is(Items.MELON_SEEDS)||stack.is(Items.PUMPKIN_SEEDS)||stack.is(Items.TORCHFLOWER_SEEDS);
    }
    public static int extraUpperBound(double luck) {
        int luckBonus = (int)Math.min(3, Math.floor(Math.max(0, Double.isFinite(luck) ? luck : 0) / 3));
        return ItemConfig.MAX_EXTRA.get() + luckBonus;
    }

    private static int rollProduce(Player player) {
        if (!AccessoryEvents.hasHarvestEffect(player, AccessoryType.HARVEST_GLOVES)
                || player.getRandom().nextFloat() >= ItemConfig.HARVEST_CHANCE.get()) return 0;
        int min = Math.min(ItemConfig.MIN_EXTRA.get(), ItemConfig.MAX_EXTRA.get());
        int max = extraUpperBound(player.getAttributeValue(Attributes.LUCK));
        return min + player.getRandom().nextInt(max - min + 1);
    }
    public static int experienceUpperBound(){return ItemConfig.SPEC.isLoaded()?ItemConfig.TILLING_RING_MAX_XP.get():10;}
    public static int experienceLowerBound(double luck){
        int base=ItemConfig.SPEC.isLoaded()?ItemConfig.TILLING_RING_MIN_XP.get():1;
        int bonus=(int)Math.min(experienceUpperBound(),Math.floor(Math.max(0,Double.isFinite(luck)?luck:0)));
        return Math.min(experienceUpperBound(),base+bonus);
    }
    private static int rollExperience(Player player){
        int min=experienceLowerBound(player.getAttributeValue(Attributes.LUCK));
        return min+player.getRandom().nextInt(experienceUpperBound()-min+1);
    }

    private record Growth(IntegerProperty property,int max){}
    private static Growth growth(BlockState state){
        if(state.getBlock() instanceof CropBlock crop){
            return new Growth(((com.starfantasy.pigworld.mixin.CropAgeAccessor)crop).farming$getAgeProperty(),crop.getMaxAge());
        }
        if(state.getBlock() instanceof NetherWartBlock)return new Growth(NetherWartBlock.AGE,3);
        if(state.getBlock() instanceof CocoaBlock)return new Growth(CocoaBlock.AGE,2);
        if(state.getBlock() instanceof SweetBerryBushBlock)return new Growth(SweetBerryBushBlock.AGE,3);
        return null;
    }
    private static boolean mature(BlockState state){
        var growth=growth(state);return growth!=null&&state.getValue(growth.property)>=(state.getBlock() instanceof SweetBerryBushBlock?2:growth.max);
    }
    private static final java.util.Set<ServerPlayer> HAT_WEARERS =
        java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void tick(LivingEvent.LivingTickEvent event){
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) return;
        if (player.isSpectator() || !AccessoryEvents.hasHarvestEffect(player, AccessoryType.SPROUTING_STRAW_HAT)) {
            HAT_WEARERS.remove(player);
            return;
        }
        var hat = AccessoryItems.get(AccessoryType.SPROUTING_STRAW_HAT);
        if (HAT_WEARERS.add(player) && !player.getCooldowns().isOnCooldown(hat))
            player.getCooldowns().addCooldown(hat, HAT_COOLDOWN);
        if(player.getCooldowns().isOnCooldown(hat))return;
        growOne(player);player.getCooldowns().addCooldown(hat,HAT_COOLDOWN);
    }
    private static void growOne(ServerPlayer player){
        var level=player.serverLevel();var center=player.blockPosition();var candidates=new ArrayList<BlockPos>();
        for(var pos:BlockPos.betweenClosed(center.offset(-GROWTH_RADIUS,-GROWTH_RADIUS,-GROWTH_RADIUS),center.offset(GROWTH_RADIUS,GROWTH_RADIUS,GROWTH_RADIUS))){
            if(pos.distSqr(center)>GROWTH_RADIUS*GROWTH_RADIUS||!level.hasChunkAt(pos))continue;
            var state=level.getBlockState(pos);var growth=growth(state);
            if(growth!=null&&state.getValue(growth.property)<growth.max&&state.canSurvive(level,pos))candidates.add(pos.immutable());
        }
        if(candidates.isEmpty())return;
        var pos=candidates.get(player.getRandom().nextInt(candidates.size()));var state=level.getBlockState(pos);var growth=growth(state);
        if(growth==null||!ForgeHooks.onCropsGrowPre(level,pos,state,true)||!level.getBlockState(pos).equals(state))return;
        if(level.setBlock(pos,state.setValue(growth.property,state.getValue(growth.property)+1),3)){
            ForgeHooks.onCropsGrowPost(level,pos,state);level.levelEvent(1505,pos,0);
        }
    }
    @SubscribeEvent public static void clearAbortedHarvest(TickEvent.ServerTickEvent event){
        if(event.phase==TickEvent.Phase.START)HARVESTS.remove();
    }
    private FarmingAccessories(){}
}
