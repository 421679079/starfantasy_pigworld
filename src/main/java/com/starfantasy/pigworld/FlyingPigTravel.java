package com.starfantasy.pigworld;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** World mutations are drained at END, after all level/entity traversals. */
@Mod.EventBusSubscriber(modid=PigWorldMod.ID)
public final class FlyingPigTravel {
    private record Move(FlyingPig pig,Player player,boolean entry) { }
    public record Landing(Vec3 player,Vec3 pig) { }
    private static final Map<MinecraftServer,Map<UUID,Move>> MOVES=new IdentityHashMap<>();

    public static double takeoffHeight() { return Math.min(320,BigPigConfig.ENTRY_HEIGHT.get()-10); }
    public static void requestEntry(FlyingPig pig) {
        if(pig.level().dimension()!=Level.OVERWORLD || !(pig.getControllingPassenger() instanceof ServerPlayer p))return;
        if(pig.getY()>takeoffHeight())CitizenAdvancements.award(p,"pig_takeoff");
        if(pig.getY()>BigPigConfig.ENTRY_HEIGHT.get()&&pig.level().getGameTime()>=pig.nextEntryAttempt){
            pig.nextEntryAttempt=pig.level().getGameTime()+100;queue(pig,p,true);
        }
    }
    public static void requestFollow(FlyingPig pig,Player player) { queue(pig,player,false); }
    private static void queue(FlyingPig pig,Player player,boolean entry) {
        if(pig.level() instanceof ServerLevel level)MOVES.computeIfAbsent(level.getServer(),s->new LinkedHashMap<>()).putIfAbsent(pig.getUUID(),new Move(pig,player,entry));
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;
        var server=event.getServer();
        var batch=MOVES.remove(server);if(batch==null)return;
        for(var m:batch.values()) {
            if(!m.pig.isAlive()||m.pig.isRemoved()||!m.player.isAlive()||m.pig.level()!=m.player.level())continue;
            if(m.entry)enter(m.pig,(ServerPlayer)m.player);else follow(m.pig,m.player);
        }
    }
    private static void follow(FlyingPig pig,Player owner) {
        if(!pig.isTamed()||!owner.getUUID().equals(pig.ownerId())||pig.mode()!=FlyingPig.Mode.FOLLOW||pig.isVehicle()||pig.isLeashed()||pig.distanceToSqr(owner)<=144)return;
        var level=(ServerLevel)pig.level();
        for(int i=0;i<12;i++) {
            double angle=pig.getRandom().nextDouble()*Math.PI*2,radius=2+pig.getRandom().nextDouble()*2;
            var pos=new Vec3(owner.getX()+Math.cos(angle)*radius,owner.getY()+.2,owner.getZ()+Math.sin(angle)*radius);
            if(!level.hasChunkAt(BlockPos.containing(pos)))continue;
            var box=pig.getBoundingBox().move(pos.subtract(pig.position()));
            if(!level.getWorldBorder().isWithinBounds(box)||!level.noCollision(pig,box)||level.containsAnyLiquid(box))continue;
            pig.teleportTo(pos.x,pos.y,pos.z);pig.setDeltaMovement(Vec3.ZERO);break;
        }
    }
    private static void enter(FlyingPig pig,ServerPlayer player) {
        if(pig.level().dimension()!=Level.OVERWORLD||pig.getY()<=BigPigConfig.ENTRY_HEIGHT.get()||player.getVehicle()!=pig||pig.transferring)return;
        var target=player.server.getLevel(PigWorldMod.WORLD);if(target==null)return;
        StarSpringSite.ensure(target);
        var landing=findLanding(target,player,pig);if(landing==null)return;
        final Vec3 pos=landing.pig();float yaw=player.getYRot();
        target.getChunkSource().addRegionTicket(TicketType.POST_TELEPORT,new ChunkPos(BlockPos.containing(pos)),2,player.getId());
        pig.transferring=true;player.stopRiding();
        Entity moved=pig.changeDimension(target,new ITeleporter(){
            @Override public PortalInfo getPortalInfo(Entity entity,ServerLevel destination,java.util.function.Function<ServerLevel,PortalInfo> fallback){return new PortalInfo(pos,Vec3.ZERO,yaw,0);}
            @Override public Entity placeEntity(Entity entity,ServerLevel current,ServerLevel destination,float rotation,java.util.function.Function<Boolean,Entity> reposition){return reposition.apply(false);}
        });
        if(!(moved instanceof FlyingPig flying)) { pig.transferring=false;if(pig.isAlive()&&!pig.isRemoved())player.startRiding(pig,true);return; }
        flying.transferring=false;flying.setDeltaMovement(Vec3.ZERO);flying.setFlightInput(0);
        var feet=landing.player();
        player.teleportTo(target,feet.x,feet.y,feet.z,yaw,player.getXRot());
        player.setDeltaMovement(Vec3.ZERO);player.fallDistance=0;flying.fallDistance=0;
        if(flying.isTamed())flying.setMode(FlyingPig.Mode.FOLLOW);
    }
    public static Landing findLanding(ServerLevel level,Player player,Entity pig) {
        double start=level.random.nextDouble()*Math.PI*2;
        int fallbackX=(int)Math.round(Math.cos(start)*250),fallbackZ=(int)Math.round(Math.sin(start)*250);
        for(int attempt=0;attempt<12;attempt++){
            double angle=start+attempt*Math.PI/6,radius=210+level.random.nextInt(81);
            int cx=(int)Math.round(Math.cos(angle)*radius),cz=(int)Math.round(Math.sin(angle)*radius);
            for(int dx=-4;dx<=4;dx+=2)for(int dz=-4;dz<=4;dz+=2){
                int x=cx+dx,z=cz+dz;
                if(!inEntryRing(x+.5,z+.5)||!inEntryRing(x+2.5,z+.5))continue;
                var a=ground(level,x,z,player);var b=ground(level,x+2,z,pig);
                if(a!=null&&b!=null&&Math.abs(a.y-b.y)<=1)return new Landing(a,b);
            }
        }
        // An ocean origin needs a small solid landing pad rather than an unsafe water/air spawn.
        int y=level.getMinBuildHeight()+1;
        for(int x=fallbackX-2;x<=fallbackX+2;x++)for(int z=fallbackZ-2;z<=fallbackZ+2;z++){
            level.getChunk(x>>4,z>>4);
            y=Math.max(y,level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z));
        }
        if(y+3>=level.getMaxBuildHeight())return null;
        for(int x=fallbackX-2;x<=fallbackX+2;x++)for(int z=fallbackZ-2;z<=fallbackZ+2;z++) {
            var floor=new BlockPos(x,y,z);
            if(!level.getWorldBorder().isWithinBounds(floor))return null;
            for(int dy=0;dy<=3;dy++)if(!level.getBlockState(floor.above(dy)).canBeReplaced())return null;
        }
        for(int x=fallbackX-2;x<=fallbackX+2;x++)for(int z=fallbackZ-2;z<=fallbackZ+2;z++)level.setBlock(new BlockPos(x,y,z),PigWorldContent.ROSE_SOIL.get().defaultBlockState(),3);
        return new Landing(new Vec3(fallbackX-.5,y+1,fallbackZ+.5),new Vec3(fallbackX+1.5,y+1,fallbackZ+.5));
    }
    public static boolean inEntryRing(double x,double z){double r=x*x+z*z;return r>=200*200&&r<=300*300;}
    public static Vec3 ground(ServerLevel level,int x,int z,Entity entity) {
        level.getChunk(x>>4,z>>4);
        int y=level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);
        var feet=new BlockPos(x,y,z);var below=feet.below();var block=level.getBlockState(below);
        if(!level.getFluidState(below).isEmpty()||!block.isFaceSturdy(level,below,net.minecraft.core.Direction.UP)
            ||block.is(net.minecraft.tags.BlockTags.LOGS)||block.is(net.minecraft.tags.BlockTags.LEAVES)
            ||block.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK)||block.is(net.minecraft.world.level.block.Blocks.CACTUS)
            ||block.is(net.minecraft.world.level.block.Blocks.CAMPFIRE)||block.is(net.minecraft.world.level.block.Blocks.SOUL_CAMPFIRE))return null;
        var pos=Vec3.atBottomCenterOf(feet);var box=entity.getBoundingBox().move(pos.subtract(entity.position()));
        if(!level.getWorldBorder().isWithinBounds(box)||!level.noCollision(box)||level.containsAnyLiquid(box))return null;
        for(int dy=0;dy<2;dy++){
            var state=level.getBlockState(feet.above(dy));
            if(state.is(PigWorldContent.STAR_SPRING_PORTAL.get())||state.is(net.minecraft.tags.BlockTags.FIRE)||state.is(net.minecraft.world.level.block.Blocks.SWEET_BERRY_BUSH)||state.is(net.minecraft.world.level.block.Blocks.POWDER_SNOW))return null;
        }
        return pos;
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent event) { MOVES.remove(event.getServer()); }
    private FlyingPigTravel() { }
}
