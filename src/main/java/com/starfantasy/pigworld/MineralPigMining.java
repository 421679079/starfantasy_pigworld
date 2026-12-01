package com.starfantasy.pigworld;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=PigWorldMod.ID)
public final class MineralPigMining {
    private static final String PROTECTED_UNTIL="starfantasy_pigworld:mining_protected_until";
    public static boolean protectedFromMining(Pig pig){return pig.getPersistentData().getLong(PROTECTED_UNTIL)>pig.level().getGameTime();}
    public static void protectForTicks(Pig pig,int ticks){pig.getPersistentData().putLong(PROTECTED_UNTIL,pig.level().getGameTime()+ticks);}
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void protectAttack(AttackEntityEvent event){
        if(event.getTarget() instanceof Pig pig&&protectedFromMining(pig))event.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void protectDamage(LivingAttackEvent event){
        if(event.getEntity() instanceof Pig pig&&protectedFromMining(pig))event.setCanceled(true);
    }

    private record Pending(ServerLevel level,RarePig source,ServerPlayer player,PigMineral mineral,ItemStack tool,int fortune){}
    private static final Map<MinecraftServer,Map<UUID,Pending>> PENDING=new IdentityHashMap<>();

    public static boolean isPickaxe(ItemStack stack){return stack.is(ItemTags.PICKAXES)||stack.canPerformAction(ToolActions.PICKAXE_DIG);}
    public static boolean canMine(ItemStack stack,PigMineral mineral){return isPickaxe(stack)&&stack.isCorrectToolForDrops(mineral.ore());}

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void attack(AttackEntityEvent event){
        if(!(event.getTarget() instanceof RarePig pig))return;
        PigMineral mineral=PigMineral.of(pig.getType());
        ItemStack tool=event.getEntity().getMainHandItem();
        if(mineral==null||!isPickaxe(tool))return;
        // Stop vanilla damage, fire aspect and combat loot before any attack side effects.
        event.setCanceled(true);
        if(!(event.getEntity() instanceof ServerPlayer player)||!(pig.level() instanceof ServerLevel level)
                ||player.isSpectator()||!pig.isAlive()||!pig.isAddedToWorld())return;
        if(!canMine(tool,mineral)){
            level.playSound(null,pig.blockPosition(),SoundEvents.ANVIL_LAND,SoundSource.NEUTRAL,.6F,1F);
            player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.stronger_pickaxe"),true);
            return;
        }
        synchronized(PENDING){
            PENDING.computeIfAbsent(level.getServer(),s->new LinkedHashMap<>()).putIfAbsent(pig.getUUID(),
                new Pending(level,pig,player,mineral,tool,tool.getEnchantmentLevel(Enchantments.BLOCK_FORTUNE)));
        }
    }

    @SubscribeEvent public static void end(TickEvent.ServerTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        Map<UUID,Pending> batch;
        synchronized(PENDING){batch=PENDING.remove(event.getServer());}
        if(batch==null)return;
        // Drain first: replacement/drop callbacks cannot mutate this batch or an engine entity traversal.
        for(var request:batch.values())complete(request);
    }

    private static void complete(Pending request){
        var source=request.source;var level=request.level;var player=request.player;
        if(!source.isAlive()||source.isRemoved()||source.level()!=level||level.getEntity(source.getUUID())!=source)return;
        Pig normal=EntityType.PIG.create(level);if(normal==null)return;
        var saved=new CompoundTag();source.saveWithoutId(saved);saved.remove("Passengers");saved.remove("PigCombatInitialized");
        normal.load(saved);
        normal.getAttribute(Attributes.ARMOR).setBaseValue(0);
        normal.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(0);
        normal.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0);
        normal.getPersistentData().putBoolean(RarePigSpawns.CHECKED,true);
        normal.getPersistentData().putBoolean(RarePigSpawns.GROWTH_CHECKED,true);
        normal.hurtTime=0;normal.hurtDuration=0;
        protectForTicks(normal,20);
        var passengers=List.copyOf(source.getPassengers());var vehicle=source.getVehicle();var leash=source.getLeashHolder();
        if(leash!=null)source.dropLeash(true,false);
        source.discard();
        boolean converted=level.addFreshEntity(normal);
        Pig result=converted?normal:source;
        if(!converted){
            source.revive();
            if(!level.addFreshEntity(source))throw new IllegalStateException("Could not restore mined pig after replacement was rejected");
        }
        if(leash!=null&&!leash.isRemoved()&&leash.level()==level)result.setLeashedTo(leash,true);
        if(vehicle!=null&&!vehicle.isRemoved()&&vehicle.level()==level)result.startRiding(vehicle,true);
        for(var passenger:passengers)if(!passenger.isRemoved()&&passenger.level()==level)passenger.startRiding(result,true);
        if(!converted)return;

        int count=request.mineral.miningCount(source.getRandom(),request.fortune);
        while(count>0){int amount=Math.min(count,request.mineral.item.getMaxStackSize());normal.spawnAtLocation(new ItemStack(request.mineral.item,amount));count-=amount;}
        var sound=request.mineral.ore().getSoundType(level,normal.blockPosition(),player);
        level.playSound(null,normal.blockPosition(),sound.getBreakSound(),SoundSource.NEUTRAL,1F,1F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,request.mineral.ore()),
            normal.getX(),normal.getY()+normal.getBbHeight()*.5,normal.getZ(),32,.35,.3,.35,.12);
        request.tool.hurtAndBreak(1,player,p->p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
        player.resetAttackStrengthTicker();
        var advancement=player.server.getAdvancements().getAdvancement(PigWorldMod.id("mine_mineral_pig"));
        if(advancement!=null)player.getAdvancements().award(advancement,"completed");
    }

    @SubscribeEvent public static void stopped(ServerStoppedEvent event){synchronized(PENDING){PENDING.remove(event.getServer());}}
}
