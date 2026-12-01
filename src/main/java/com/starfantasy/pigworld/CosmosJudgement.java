package com.starfantasy.pigworld;

import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

/** The level tracks the encounter even after its pig is removed. */
@Mod.EventBusSubscriber(modid=PigWorldMod.ID)
public final class CosmosJudgement {
    // The hovering pig's center is already 57.5 blocks above level ground.
    private static final double INITIAL_PULL_RADIUS = 70.0;

    public static final class State extends SavedData {
        public UUID encounter;public long ticks;public int kills;public Vec3 pending;public boolean announced;public long nextThunder,lastThunder,thunderCount;
        static State load(CompoundTag tag){var s=new State();s.encounter=tag.hasUUID("Encounter")?tag.getUUID("Encounter"):null;s.ticks=tag.getLong("Ticks");s.kills=tag.getInt("Kills");s.announced=tag.getBoolean("Announced");s.nextThunder=tag.getLong("NextThunder");s.lastThunder=tag.getLong("LastThunder");s.thunderCount=tag.getLong("ThunderCount");if(tag.getBoolean("Pending"))s.pending=new Vec3(tag.getDouble("X"),tag.getDouble("Y"),tag.getDouble("Z"));return s;}
        @Override public CompoundTag save(CompoundTag tag){if(encounter!=null)tag.putUUID("Encounter",encounter);tag.putLong("Ticks",ticks);tag.putInt("Kills",kills);tag.putBoolean("Announced",announced);tag.putLong("NextThunder",nextThunder);tag.putLong("LastThunder",lastThunder);tag.putLong("ThunderCount",thunderCount);if(pending!=null){tag.putBoolean("Pending",true);tag.putDouble("X",pending.x);tag.putDouble("Y",pending.y);tag.putDouble("Z",pending.z);}return tag;}
    }
    public static State state(ServerLevel level){return level.getDataStorage().computeIfAbsent(State::load,State::new,PigWorldMod.ID+"_cosmos_judgement");}
    public static void observe(ServerLevel level,CosmosPig pig){var s=state(level);if(s.encounter==null&&pig.isAlive()){s.encounter=pig.getUUID();s.ticks=0;s.announced=false;s.nextThunder=0;s.lastThunder=0;s.thunderCount=0;s.setDirty();}}
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void killed(LivingDeathEvent event){
        if(event.isCanceled()||!(event.getEntity().level() instanceof ServerLevel level)||level.dimension()!=PigWorldMod.WORLD
                ||!(event.getEntity() instanceof Pig)||event.getEntity() instanceof ZombiePig||!(event.getSource().getEntity() instanceof ServerPlayer player))return;
        var s=state(level);if(s.pending!=null)return;
        if(++s.kills>=100)s.pending=player.position();s.setDirty();
    }
    public static double radius(long ticks){return INITIAL_PULL_RADIUS+ticks*.05;}
    public static float beamRadius(long ticks){return (float)Math.min(200D,radius(ticks));}
    public static double speed(long ticks){return Math.min(10D,.1D+ticks*.001);}
    public static Vec3 pull(Vec3 position,Vec3 center,double speed){var delta=center.subtract(position);double distance=delta.length();return distance<1e-8?center:position.add(delta.scale(Math.min(speed,distance)/distance));}
    /** Runs after chunk lease reconciliation at ServerTick.END. */
    public static void tick(MinecraftServer server){for(var level:server.getAllLevels()){
        var s=level.getDataStorage().get(State::load,PigWorldMod.ID+"_cosmos_judgement");if(s==null)continue;
        if(s.encounter==null){
            if(s.pending!=null){
                double angle=level.random.nextDouble()*Math.PI*2;var p=s.pending.add(Math.cos(angle)*50,0,Math.sin(angle)*50);
                var pig=PigWorldEntities.COSMOS.get().create(level);pig.moveTo(p);if(level.addFreshEntity(pig)){s.kills=0;s.pending=null;observe(level,pig);s.setDirty();}
            }
            continue;
        }
        // A new threshold during an existing encounter is a silently rejected duplicate summon.
        if(s.pending!=null){s.pending=null;s.kills=0;s.setDirty();}
        var players=List.copyOf(level.players());var pig=CosmosPigLifecycle.find(level,s.encounter);
        if(players.isEmpty()){
            CosmosNetwork.removed(level,s.encounter);
            s.encounter=null;s.ticks=0;s.setDirty();
            if(pig!=null&&!pig.isRemoved())pig.discard();
            var text=Component.translatable("message.starfantasy_pigworld.cosmos_vanished",PigWorldEntities.COSMOS.get().getDescription()).withStyle(ChatFormatting.GREEN);
            for(var player:server.getPlayerList().getPlayers())player.displayClientMessage(text,true);
            continue;
        }
        // Persisted ticking chunks can restore their entities asynchronously on server startup.
        if(pig==null&&s.encounter.equals(CosmosPigLifecycle.index(level).owner))continue;
        if(pig==null||!pig.isAlive()||pig.isRemoved()){
            CosmosNetwork.removed(level,s.encounter);
            s.encounter=null;s.ticks=0;s.setDirty();
            for(var player:players)if(returnHome(player,false))player.kill();
            continue;
        }
        var center=pig.getBoundingBox().getCenter();ServerPlayer nearest=null;double best=Double.MAX_VALUE;
        for(var player:players)if(player.isAlive()){double d=player.position().distanceToSqr(center);if(d<best){best=d;nearest=player;}}
        if(nearest!=null)pig.face(nearest.getEyePosition());
        if(!pig.initialized())continue;
        if(!s.announced&&pig.age(0)>=CosmosPig.DESCENT_TICKS){
            s.announced=true;s.setDirty();var text=Component.translatable("message.starfantasy_pigworld.cosmos_arrived",PigWorldEntities.COSMOS.get().getDescription()).withStyle(ChatFormatting.RED);
            CosmosNetwork.title(level,pig.getUUID());
            for(var player:players){player.displayClientMessage(text,true);player.sendSystemMessage(text);}
        }
        if(pig.introducing())continue;
        if(nearest!=null)pig.pursue(nearest.position());else pig.stopPursuit();center=pig.getBoundingBox().getCenter();
        if(s.nextThunder==0)s.nextThunder=s.ticks+10+level.random.nextInt(11);
        if(s.ticks>=s.nextThunder){
            double angle=level.random.nextDouble()*Math.PI*2,radius=(27.5+level.random.nextDouble()*3)*CosmosPig.LIGHTNING_SPACING;
            double x=pig.getX()+Math.cos(angle)*radius,z=pig.getZ()+Math.sin(angle)*radius;
            int bx=net.minecraft.util.Mth.floor(x),bz=net.minecraft.util.Mth.floor(z);
            double y=level.hasChunk(bx>>4,bz>>4)?level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,bx,bz):pig.getY()-2.3*CosmosPig.ARRIVAL_SCALE;
            CosmosNetwork.lightning(level,pig.getUUID(),new Vec3(x,y,z),level.random.nextLong());
            s.lastThunder=s.ticks;s.thunderCount++;s.nextThunder=s.ticks+10+level.random.nextInt(11);
        }
        double range=radius(s.ticks),step=speed(s.ticks);s.ticks++;s.setDirty();
        for(var player:players){
            if(!player.isAlive())continue;double distance=player.position().distanceTo(center);if(distance>range)continue;
            var next=pull(player.position(),center,step);
            if(distance<=5||next.distanceToSqr(center)<=25){returnHome(player,true);continue;}
            CosmosNetwork.pull(player,player.position(),next);
            player.stopRiding();player.setDeltaMovement(next.subtract(player.position()));player.fallDistance=0;
            if(player.connection instanceof CosmosPullConnection guard)guard.pigworld$pulling(level.getServer().getTickCount());
        }
    }}
    public static boolean returnHome(ServerPlayer player,boolean message){
        var target=player.server.overworld();var landing=StarSpringTravel.spawnLanding(target,player);
        if(landing==null)landing=Vec3.atBottomCenterOf(target.getSharedSpawnPos().above());
        target.getChunkAt(net.minecraft.core.BlockPos.containing(landing));player.stopRiding();player.teleportTo(target,landing.x,landing.y,landing.z,target.getSharedSpawnAngle(),0);
        if(player.serverLevel()!=target)return false;player.setDeltaMovement(Vec3.ZERO);player.fallDistance=0;player.setPortalCooldown();
        if(message){var text=Component.translatable("message.starfantasy_pigworld.cosmos_expelled",PigWorldEntities.COSMOS.get().getDescription(),PigWorldMod.worldName()).withStyle(ChatFormatting.WHITE);player.displayClientMessage(text,true);player.sendSystemMessage(text);}
        return true;
    }
    private CosmosJudgement(){}
}
