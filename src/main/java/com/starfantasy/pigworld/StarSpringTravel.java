package com.starfantasy.pigworld;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Contact only queues a request. Dimension changes happen after entity-section traversal. */
@Mod.EventBusSubscriber(modid=PigWorldMod.ID)
public final class StarSpringTravel {
    private record Return(ServerPlayer player,BlockPos portal){}
    private static final Map<MinecraftServer,Map<UUID,Return>> RETURNS=new IdentityHashMap<>();
    public static void contact(Level level,BlockPos pos,Entity entity) {
        if(level.dimension()!=PigWorldMod.WORLD||!(entity instanceof ServerPlayer player)||player.isSpectator()||!player.isAlive())return;
        if(!player.getBoundingBox().intersects(new AABB(pos)))return;
        RETURNS.computeIfAbsent(player.server,s->new LinkedHashMap<>()).putIfAbsent(player.getUUID(),new Return(player,pos.immutable()));
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;
        var batch=RETURNS.remove(event.getServer());if(batch==null)return;
        for(var request:batch.values()){
            var player=request.player;var source=player.serverLevel();
            if(!player.isAlive()||player.isRemoved()||player.isSpectator()||source.dimension()!=PigWorldMod.WORLD
                    ||!player.getBoundingBox().intersects(new AABB(request.portal))
                    ||!source.getBlockState(request.portal).is(PigWorldContent.STAR_SPRING_PORTAL.get()))continue;
            var target=player.server.overworld();var landing=spawnLanding(target,player);
            if(landing==null)continue;
            target.getChunkSource().addRegionTicket(TicketType.POST_TELEPORT,new ChunkPos(BlockPos.containing(landing)),2,player.getId());
            player.stopRiding();player.teleportTo(target,landing.x,landing.y,landing.z,target.getSharedSpawnAngle(),0);
            if(player.serverLevel()==target){
                player.setDeltaMovement(Vec3.ZERO);player.fallDistance=0;player.setPortalCooldown();
                CitizenAdvancements.award(player,"waking_dream");
            }
        }
    }
    public static Vec3 spawnLanding(ServerLevel level,ServerPlayer player) {
        var spawn=level.getSharedSpawnPos();level.getChunkAt(spawn);
        for(int dy=0;dy<=4;dy++){
            var feet=spawn.above(dy);var pos=Vec3.atBottomCenterOf(feet);
            if(safe(level,player,pos))return pos;
        }
        for(int r=0;r<=16;r++)for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){
            if(Math.max(Math.abs(x),Math.abs(z))!=r)continue;
            var pos=FlyingPigTravel.ground(level,spawn.getX()+x,spawn.getZ()+z,player);
            if(pos!=null)return pos;
        }
        // Build a landing pad if the spawn search found no safe ground.
        int y=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,spawn.getX(),spawn.getZ());
        if(y+3>=level.getMaxBuildHeight())return null;
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++){
            var floor=new BlockPos(spawn.getX()+x,y,spawn.getZ()+z);
            if(!level.getWorldBorder().isWithinBounds(floor))return null;
            for(int dy=0;dy<=3;dy++)if(!level.getBlockState(floor.above(dy)).canBeReplaced())return null;
        }
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)level.setBlock(new BlockPos(spawn.getX()+x,y,spawn.getZ()+z),Blocks.STONE.defaultBlockState(),3);
        return Vec3.atBottomCenterOf(new BlockPos(spawn.getX(),y+1,spawn.getZ()));
    }
    private static boolean safe(ServerLevel level,Entity entity,Vec3 pos){
        var feet=BlockPos.containing(pos);var below=feet.below();var floor=level.getBlockState(below);
        var box=entity.getBoundingBox().move(pos.subtract(entity.position()));
        return floor.isFaceSturdy(level,below,net.minecraft.core.Direction.UP)&&level.getFluidState(below).isEmpty()
                &&!floor.is(Blocks.MAGMA_BLOCK)&&!floor.is(Blocks.CAMPFIRE)&&!floor.is(Blocks.SOUL_CAMPFIRE)
                &&!floor.is(Blocks.CACTUS)&&level.getWorldBorder().isWithinBounds(box)&&level.noCollision(entity,box)&&!level.containsAnyLiquid(box)
                &&!level.getBlockState(feet).is(net.minecraft.tags.BlockTags.FIRE)&&!level.getBlockState(feet).is(Blocks.SWEET_BERRY_BUSH);
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent event){RETURNS.remove(event.getServer());}
    private StarSpringTravel(){}
}
