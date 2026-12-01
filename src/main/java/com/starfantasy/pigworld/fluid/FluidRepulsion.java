package com.starfantasy.pigworld.fluid;

import com.starfantasy.pigworld.PigWorldMod;
import com.starfantasy.pigworld.accessory.AccessoryEvents;
import com.starfantasy.pigworld.accessory.AccessoryType;
import com.starfantasy.pigworld.config.ItemConfig;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Block states hold the restoration data. The server thread maintains the in-memory zone indexes. */
@Mod.EventBusSubscriber(modid=PigWorldMod.ID)
public final class FluidRepulsion {
    public static final String DISABLED="starfantasy_pigworld:fluid_repulsion_disabled";
    private static final Map<ServerLevel,Map<UUID,Zone>> ZONES=new IdentityHashMap<>();
    private static final Map<ServerLevel,Set<Long>> RECORDS=new IdentityHashMap<>();
    private record Zone(ServerPlayer player,BlockPos center,int radius,int mask){}
    private static CompoundTag persisted(Player player){
        var root=player.getPersistentData();
        if(!root.contains(Player.PERSISTED_NBT_TAG,10))root.put(Player.PERSISTED_NBT_TAG,new CompoundTag());
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }
    public static boolean enabled(Player player){return !persisted(player).getBoolean(DISABLED);}
    public static void setEnabled(ServerPlayer player,boolean enabled){
        persisted(player).putBoolean(DISABLED,!enabled);
        if(enabled)update(player);else release(player.getUUID());
    }
    public static void toggle(ServerPlayer player){
        boolean next=!enabled(player);setEnabled(player,next);
        player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.fluid_"+(next?"on":"off")),true);
    }
    public static int radius(){return ItemConfig.SPEC.isLoaded()?ItemConfig.FLUID_REPULSION_RADIUS.get():5;}
    private static int mask(ServerPlayer player){
        if(!player.isAlive()||player.isSpectator()||player instanceof FakePlayer||!enabled(player))return 0;
        if(AccessoryEvents.equipped(player,AccessoryType.BOUNDARY_BROOCH))return 3;
        int result=0;if(AccessoryEvents.equipped(player,AccessoryType.TIDE_BROOCH))result|=1;
        if(AccessoryEvents.equipped(player,AccessoryType.MAGMA_BROOCH))result|=2;return result;
    }
    public static boolean protectedAt(ServerLevel level,BlockPos pos,boolean lava){
        var zones=ZONES.get(level);if(zones==null)return false;
        for(var zone:zones.values()){
            var player=zone.player;
            if(player.level()!=level||!player.isAlive()||player.isSpectator()||!enabled(player)||(zone.mask&(lava?2:1))==0)continue;
            if(pos.distSqr(zone.center)<=zone.radius*zone.radius)return true;
        }
        return false;
    }
    public static boolean blocksFlow(ServerLevel level,BlockPos pos,Fluid fluid){
        if(fluid.is(FluidTags.WATER))return protectedAt(level,pos,false);
        if(fluid.is(FluidTags.LAVA))return protectedAt(level,pos,true);return false;
    }
    public static void update(ServerPlayer player){
        var level=player.serverLevel();int mask=mask(player);
        var zones=ZONES.computeIfAbsent(level,key->new HashMap<>());
        if(mask==0){var previous=zones.remove(player.getUUID());if(previous!=null)wakeBoundary(level,previous);return;}
        var center=player.blockPosition().above();int radius=radius();
        var previous=zones.put(player.getUUID(),new Zone(player,center,radius,mask));
        if(previous!=null&&(!previous.center.equals(center)||previous.radius!=radius||previous.mask!=mask))wakeBoundary(level,previous);
        for(var pos:BlockPos.betweenClosed(center.offset(-radius,-radius,-radius),center.offset(radius,radius,radius))){
            if(pos.distSqr(center)>radius*radius||!level.hasChunkAt(pos))continue;
            var state=level.getBlockState(pos);
            if((state.is(Blocks.WATER)&&(mask&1)!=0)||(state.is(Blocks.LAVA)&&(mask&2)!=0))
                level.setBlock(pos,FluidRepulsionBlocks.BARRIER.get().record(state),Block.UPDATE_CLIENTS);
        }
    }
    public static void remember(ServerLevel level,BlockPos pos){RECORDS.computeIfAbsent(level,key->new HashSet<>()).add(pos.asLong());}
    public static void forget(ServerLevel level,BlockPos pos){var records=RECORDS.get(level);if(records!=null)records.remove(pos.asLong());}
    public static void restore(ServerLevel level,BlockPos pos){
        if(!level.hasChunkAt(pos))return;
        var state=level.getBlockState(pos);
        if (state.is(FluidRepulsionBlocks.BARRIER.get())) {
            var original = FluidBarrierBlock.original(state);
            level.setBlock(pos, original, Block.UPDATE_ALL);
            var fluid = original.getFluidState().getType();
            level.scheduleTick(pos, fluid, fluid.getTickDelay(level));
        }
        forget(level,pos);
    }
    public static void restoreUnprotected(ServerLevel level){
        var records=RECORDS.get(level);if(records==null)return;
        for(long packed:new ArrayList<>(records)){
            var pos=BlockPos.of(packed);if(!level.hasChunkAt(pos)){records.remove(packed);continue;}
            var state=level.getBlockState(pos);
            if(!state.is(FluidRepulsionBlocks.BARRIER.get())){records.remove(packed);continue;}
            if(!protectedAt(level,pos,state.getValue(FluidBarrierBlock.LAVA)))restore(level,pos);
        }
    }
    public static void release(UUID player){
        for(var entry:ZONES.entrySet()){var previous=entry.getValue().remove(player);if(previous!=null)wakeBoundary(entry.getKey(),previous);}
        for(var level:new ArrayList<>(RECORDS.keySet()))restoreUnprotected(level);
    }
    private static void wakeBoundary(ServerLevel level,Zone zone){
        int extent=zone.radius+1;
        for(var pos:BlockPos.betweenClosed(zone.center.offset(-extent,-extent,-extent),zone.center.offset(extent,extent,extent))){
            double distance=pos.distSqr(zone.center);if(distance<=zone.radius*zone.radius||distance>extent*extent||!level.hasChunkAt(pos))continue;
            var fluid=level.getFluidState(pos);if(!fluid.isEmpty())level.scheduleTick(pos,fluid.getType(),fluid.getType().getTickDelay(level));
        }
    }
    public static void recoverChunk(ServerLevel level,LevelChunk chunk){
        // Rebuild the optional runtime index from the native, saved block-state records.
        var sections=chunk.getSections();
        for(int index=0;index<sections.length;index++){
            var section=sections[index];if(!section.maybeHas(state->state.is(FluidRepulsionBlocks.BARRIER.get())))continue;
            int baseY=level.getMinBuildHeight()+index*16;
            for(int y=0;y<16;y++)for(int z=0;z<16;z++)for(int x=0;x<16;x++)if(section.getBlockState(x,y,z).is(FluidRepulsionBlocks.BARRIER.get())){
                var pos=new BlockPos(chunk.getPos().getMinBlockX()+x,baseY+y,chunk.getPos().getMinBlockZ()+z);
                remember(level,pos);level.scheduleTick(pos,FluidRepulsionBlocks.BARRIER.get(),1);
            }
        }
        restoreUnprotected(level);
    }
    @SubscribeEvent public static void playerTick(TickEvent.PlayerTickEvent event){
        if(event.phase==TickEvent.Phase.START&&event.player instanceof ServerPlayer player)update(player);
    }
    @SubscribeEvent public static void serverTick(TickEvent.ServerTickEvent event){
        if(event.phase==TickEvent.Phase.END)for(var level:new ArrayList<>(RECORDS.keySet()))restoreUnprotected(level);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event){release(event.getEntity().getUUID());}
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event){release(event.getEntity().getUUID());}
    @SubscribeEvent public static void death(LivingDeathEvent event){if(event.getEntity() instanceof ServerPlayer player)release(player.getUUID());}
    @SubscribeEvent public static void clonePlayer(PlayerEvent.Clone event){
        persisted(event.getEntity()).putBoolean(DISABLED,!enabled(event.getOriginal()));release(event.getOriginal().getUUID());
    }
    @SubscribeEvent public static void chunkLoad(ChunkEvent.Load event){
        if(event.getLevel() instanceof ServerLevel level&&event.getChunk() instanceof LevelChunk chunk)
            level.getServer().execute(()->{if(level.hasChunk(chunk.getPos().x,chunk.getPos().z))recoverChunk(level,chunk);});
    }
    @SubscribeEvent public static void chunkUnload(ChunkEvent.Unload event){
        if(event.getLevel() instanceof ServerLevel level){var records=RECORDS.get(level);if(records!=null){var chunk=event.getChunk().getPos();records.removeIf(p->{var pos=BlockPos.of(p);return (pos.getX()>>4)==chunk.x&&(pos.getZ()>>4)==chunk.z;});}}
    }
    @SubscribeEvent public static void stop(ServerStoppingEvent event){
        ZONES.clear();for(var level:new ArrayList<>(RECORDS.keySet()))restoreUnprotected(level);RECORDS.clear();
    }
    @SubscribeEvent public static void stopped(ServerStoppedEvent event){ZONES.clear();RECORDS.clear();}
    private FluidRepulsion(){}
}
