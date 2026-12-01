package com.starfantasy.pigworld;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Pig;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=PigWorldMod.ID)
public final class RarePigSpawns {
    public static final String CHECKED="starfantasy_pigworld:birth_checked";
    public static final String GROWTH_CHECKED="starfantasy_pigworld:growth_checked";
    private record Pending(ServerLevel level,Pig source,EntityType<? extends Pig> type,boolean grown){}
    private static final Map<MinecraftServer,List<Pending>> PENDING=new IdentityHashMap<>();
    public static EntityType<? extends Pig> select(int roll){
        if(roll<0||roll>=10000)throw new IllegalArgumentException("roll must be 0..9999");
        if(roll==9999)return PigWorldEntities.APOCALYPTIUM.get();
        roll/=10; // Each unit of mineral weight covers ten rolls.
        if(roll==0)return PigWorldEntities.RAINBOW.get();
        int slot=roll-1;
        for(var mineral:PigMineral.values()){if(slot<mineral.weight)return mineral.type();slot-=mineral.weight;}
        return EntityType.PIG;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void join(EntityJoinLevelEvent event){
        if(!(event.getLevel() instanceof ServerLevel level)||event.getEntity().getType()!=EntityType.PIG||event.isCanceled())return;
        Pig pig=(Pig)event.getEntity();boolean checked=pig.getPersistentData().getBoolean(CHECKED);
        // Mark births in every dimension so dimension transfers cannot reroll them later.
        pig.getPersistentData().putBoolean(CHECKED,true);
        // Babies get a separate roll when they reach adulthood.
        if(pig.isBaby())return;
        pig.getPersistentData().putBoolean(GROWTH_CHECKED,true);
        if(checked||event.loadedFromDisk()||!level.dimension().equals(PigWorldMod.WORLD))return;
        var selected=select(pig.getRandom().nextInt(10000));
        if(selected==EntityType.PIG)return;
        // Insert the replacement at tick end, outside the join callback.
        event.setCanceled(true);
        enqueue(level,pig,selected,false);
    }
    public static void grown(Pig pig){
        if(pig.getType()!=EntityType.PIG||!(pig.level() instanceof ServerLevel level)||!pig.isAddedToWorld()||pig.isBaby()||!pig.isAlive())return;
        if(pig.getPersistentData().getBoolean(GROWTH_CHECKED))return;
        // Mark maturity before the dimension check so a transfer cannot reroll it.
        pig.getPersistentData().putBoolean(GROWTH_CHECKED,true);
        pig.getPersistentData().putBoolean(CHECKED,true);
        if(!level.dimension().equals(PigWorldMod.WORLD))return;
        var selected=select(pig.getRandom().nextInt(10000));
        if(selected!=EntityType.PIG)enqueue(level,pig,selected,true);
    }
    private static void enqueue(ServerLevel level,Pig pig,EntityType<? extends Pig> type,boolean grown){
        synchronized(PENDING){PENDING.computeIfAbsent(level.getServer(),s->new ArrayList<>()).add(new Pending(level,pig,type,grown));}
    }
    @SubscribeEvent public static void end(TickEvent.ServerTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        List<Pending> batch;synchronized(PENDING){batch=PENDING.remove(event.getServer());}if(batch==null)return;
        for(var request:batch){
            Pig source=request.source;
            if(request.grown&&(source.isRemoved()||!source.isAlive()||source.isBaby()||source.level()!=request.level||request.level.getEntity(source.getUUID())!=source))continue;
            Pig rare=request.type.create(request.level);if(rare==null)throw new IllegalStateException("Missing rare pig type");
            CompoundTag saved=new CompoundTag();source.saveWithoutId(saved);saved.remove("Passengers");rare.load(saved);
            rare.getPersistentData().putBoolean(CHECKED,true);
            if(!request.grown){if(!request.level.addFreshEntity(rare))request.level.addFreshEntity(source);continue;}
            // The replacement reuses the source UUID. Reattach the live riders and leash after releasing it.
            var passengers=List.copyOf(source.getPassengers());var vehicle=source.getVehicle();var leash=source.getLeashHolder();
            if(leash!=null)source.dropLeash(true,false);
            source.discard();
            Pig result=rare;
            if(!request.level.addFreshEntity(rare)){
                source.revive();request.level.addFreshEntity(source);result=source;
            }
            if(leash!=null&&!leash.isRemoved()&&leash.level()==request.level)result.setLeashedTo(leash,true);
            if(vehicle!=null&&!vehicle.isRemoved()&&vehicle.level()==request.level)result.startRiding(vehicle,true);
            for(var passenger:passengers)if(!passenger.isRemoved()&&passenger.level()==request.level)passenger.startRiding(result,true);
        }
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent event){synchronized(PENDING){PENDING.remove(event.getServer());}}
}
