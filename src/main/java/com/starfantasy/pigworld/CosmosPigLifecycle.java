package com.starfantasy.pigworld;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.level.*;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.common.world.ForgeChunkManager;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

/** Per-dimension reservation and entity-owned persistent 5x5 leases. */
@Mod.EventBusSubscriber(modid=PigWorldMod.ID)
public final class CosmosPigLifecycle {
    public static final class Index extends SavedData {
        public UUID owner;public int chunkX,chunkZ;public boolean centered;
        static Index load(CompoundTag tag){var d=new Index();d.owner=tag.hasUUID("Owner")?tag.getUUID("Owner"):null;d.centered=tag.getBoolean("Centered");d.chunkX=tag.getInt("ChunkX");d.chunkZ=tag.getInt("ChunkZ");return d;}
        @Override public CompoundTag save(CompoundTag tag){if(owner!=null)tag.putUUID("Owner",owner);tag.putBoolean("Centered",centered);tag.putInt("ChunkX",chunkX);tag.putInt("ChunkZ",chunkZ);return tag;}
    }
    public static Index index(ServerLevel level){return level.getDataStorage().computeIfAbsent(Index::load,Index::new,PigWorldMod.ID+"_cosmos_pig");}
    private static final class Lease {
        final CosmosPig pig;Set<Long> chunks;boolean initial=true,suspended;
        Lease(CosmosPig pig,Set<Long> old){this.pig=pig;chunks=old;}
    }
    private record Release(ServerLevel level,CosmosPig pig,Set<Long> chunks){}
    private static final Map<MinecraftServer,Map<ResourceKey<Level>,Lease>> ACTIVE=new IdentityHashMap<>();
    private static final Map<MinecraftServer,List<Release>> RELEASES=new IdentityHashMap<>();
    public static Set<Long> square(int x,int z){Set<Long> set=new HashSet<>();for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++)set.add(ChunkPos.asLong(x+dx,z+dz));return set;}
    public static CosmosPig find(ServerLevel level,UUID uuid){
        var map=ACTIVE.get(level.getServer());var lease=map==null?null:map.get(level.dimension());
        return lease!=null&&lease.pig.getUUID().equals(uuid)?lease.pig:null;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void join(EntityJoinLevelEvent e){
        if(e.isCanceled()||!(e.getLevel() instanceof ServerLevel level)||!(e.getEntity() instanceof CosmosPig pig))return;
        var data=index(level);
        if(data.owner!=null&&!data.owner.equals(pig.getUUID())){e.setCanceled(true);return;}
        var active=ACTIVE.get(level.getServer());var existing=active==null?null:active.get(level.dimension());
        if(existing!=null&&existing.pig!=pig&&!existing.pig.isRemoved()&&existing.pig.isAddedToWorld()){
            e.setCanceled(true);return;
        }
        data.owner=pig.getUUID();data.setDirty();
        ACTIVE.computeIfAbsent(level.getServer(),s->new HashMap<>()).put(level.dimension(),new Lease(pig,data.centered?square(data.chunkX,data.chunkZ):new HashSet<>()));
    }
    @SubscribeEvent public static void leave(EntityLeaveLevelEvent e){
        if(!(e.getLevel() instanceof ServerLevel level)||!(e.getEntity() instanceof CosmosPig pig))return;
        var map=ACTIVE.get(level.getServer());var lease=map==null?null:map.get(level.dimension());
        // A replacement object with the same saved UUID owns its own lifecycle now.
        if(lease!=null&&lease.pig!=pig&&lease.pig.getUUID().equals(pig.getUUID()))return;
        var reason=pig.getRemovalReason();
        if(reason==null||reason==RemovalReason.UNLOADED_TO_CHUNK||reason==RemovalReason.UNLOADED_WITH_PLAYER){
            if(lease!=null&&lease.pig==pig)lease.suspended=true;
            return;
        }
        if(lease!=null&&lease.pig==pig)map.remove(level.dimension());
        var data=index(level);
        var old=lease!=null&&lease.pig==pig?Set.copyOf(lease.chunks):data.centered?square(data.chunkX,data.chunkZ):Set.<Long>of();
        if(pig.getUUID().equals(data.owner)){data.owner=null;data.centered=false;data.setDirty();}
        // Release tickets at tick end, after entity-section traversal.
        RELEASES.computeIfAbsent(level.getServer(),s->new ArrayList<>()).add(new Release(level,pig,old));
    }
    public static void validateTickets(ServerLevel level,ForgeChunkManager.TicketHelper helper){
        var data=index(level);
        for(UUID uuid:helper.getEntityTickets().keySet())if(!uuid.equals(data.owner))helper.removeAllTickets(uuid);
    }
    @SubscribeEvent public static void end(TickEvent.ServerTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;var server=e.getServer();
        var releases=RELEASES.remove(server);
        if(releases!=null)for(var r:releases){
            for(long pos:r.chunks){var cp=new ChunkPos(pos);ForgeChunkManager.forceChunk(r.level,PigWorldMod.ID,r.pig.getUUID(),cp.x,cp.z,false,true);}
            r.pig.restoreWeather();CosmosNetwork.removed(r.level,r.pig.getUUID());
        }
        var map=ACTIVE.get(server);if(map==null){CosmosJudgement.tick(server);return;}
        for(var lease:List.copyOf(map.values())){
            var pig=lease.pig;if(!(pig.level() instanceof ServerLevel level))continue;
            if(pig.isRemoved()){
                var reason=pig.getRemovalReason();
                // Untracked entities can be discarded without another tracking-end event.
                if(reason!=RemovalReason.UNLOADED_TO_CHUNK&&reason!=RemovalReason.UNLOADED_WITH_PLAYER)leave(new EntityLeaveLevelEvent(pig,level));
                continue;
            }
            if(!pig.isAddedToWorld()){
                if(lease.suspended)continue;
                if(map.get(level.dimension())==lease){map.remove(level.dimension());var data=index(level);if(pig.getUUID().equals(data.owner)){data.owner=null;data.centered=false;data.setDirty();}}
                continue;
            }
            lease.suspended=false;
            var center=pig.chunkPosition();Set<Long> current=square(center.x,center.z);
            for(long pos:current)if(lease.initial||!lease.chunks.contains(pos)){var cp=new ChunkPos(pos);ForgeChunkManager.forceChunk(level,PigWorldMod.ID,pig,cp.x,cp.z,true,true);}
            for(long pos:lease.chunks)if(!current.contains(pos)){var cp=new ChunkPos(pos);ForgeChunkManager.forceChunk(level,PigWorldMod.ID,pig,cp.x,cp.z,false,true);}
            lease.chunks=current;lease.initial=false;
            var data=index(level);if(!data.centered||data.chunkX!=center.x||data.chunkZ!=center.z){data.centered=true;data.chunkX=center.x;data.chunkZ=center.z;data.setDirty();}
            boolean begin=!pig.initialized();if(begin)pig.beginIntroduction();
            pig.maintainWeather();
            CosmosJudgement.observe(level,pig);
            if(begin||server.getTickCount()%2==0)CosmosNetwork.send(level,pig);
        }
        CosmosJudgement.tick(server);
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent e){ACTIVE.remove(e.getServer());RELEASES.remove(e.getServer());}
    private CosmosPigLifecycle(){}
}
