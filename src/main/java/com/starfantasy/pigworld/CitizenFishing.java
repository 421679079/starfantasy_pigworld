package com.starfantasy.pigworld;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.phys.*;

public final class CitizenFishing {
    private static final int MAX_WATER_DROP=6;
    private static final int[] CAST_DISTANCES={3,4,2,1};
    private static final List<BlockPos> SEARCH=new ArrayList<>();
    static {
        for(int x=-16;x<=16;x++)for(int z=-16;z<=16;z++)if(x*x+z*z<=256)
            for(int y=-4;y<=4;y++)SEARCH.add(new BlockPos(x,y,z));
        SEARCH.sort(Comparator.comparingInt(p->p.getX()*p.getX()+p.getZ()*p.getZ()+p.getY()*p.getY()*4));
    }
    private final PigVillager pig;
    private BlockPos shore,water;
    private int cursor;
    private long searchAfter,pathAfter,approachUntil,biteAt,depositAfter;
    private boolean openThroughout,unloading;
    private final List<ItemStack> catchItems=new ArrayList<>();
    public CitizenFishing(PigVillager pig){this.pig=pig;}
    private ServerLevel level(){return (ServerLevel)pig.level();}
    public void pause(){pig.setFishingVisual(null,false);biteAt=0;}
    public void reset(){pause();shore=null;water=null;cursor=0;searchAfter=0;pathAfter=0;}
    private void invalidate(){reset();searchAfter=level().getGameTime()+100+pig.getRandom().nextInt(101);}
    public void tick(){
        var level=level();long now=level.getGameTime();
        if(unloading||pig.backpackFull()||!catchItems.isEmpty()&&!pig.canStore(catchItems)){
            unloading=true;pause();deposit(now);return;
        }
        if(!catchItems.isEmpty()&&pig.fishingTarget()==null){
            storeCatch();
            return;
        }
        if(pig.workstation()==null)return;
        if(shore==null){
            findBank(now);
            if(shore==null&&now%100==pig.getId()%100){var idle=net.minecraft.world.entity.ai.util.LandRandomPos.getPos(pig,5,2);if(idle!=null)pig.getNavigation().moveTo(idle.x,idle.y,idle.z,.8);}
            return;
        }
        if(now%20==0&&(!bank(shore)||!surface(water)||!lineClear(shore,water))){invalidate();return;}
        var stand=Vec3.atBottomCenterOf(shore);
        if(pig.distanceToSqr(stand)>.64){
            pause();
            if(now>approachUntil){invalidate();return;}
            if(now>=pathAfter){pathAfter=now+40;var path=pig.getNavigation().createPath(shore,0);
                if(path==null||!path.canReach()){invalidate();return;}pig.getNavigation().moveTo(path,1);}
            return;
        }
        approachUntil=now+200;
        pig.getNavigation().stop();pig.setSpeed(0);pig.setXxa(0);pig.setZza(0);pig.setDeltaMovement(0,pig.getDeltaMovement().y,0);
        var target=floatPosition(water);
        float yaw=(float)(Math.toDegrees(Math.atan2(target.z-pig.getZ(),target.x-pig.getX()))-90);
        pig.setYRot(yaw);pig.setYBodyRot(yaw);pig.setYHeadRot(yaw);pig.getLookControl().setLookAt(target.x,target.y,target.z);
        if(pig.fishingTarget()==null){
            pig.setFishingVisual(water,false);biteAt=now+16+CitizenLevels.fishingWait(pig.careerLevel(),200+pig.getRandom().nextInt(401));
            openThroughout=openWater(level,water);
            pig.playSound(SoundEvents.FISHING_BOBBER_THROW,.5F,1F);return;
        }
        if(pig.fishingReeling()){
            if(now-pig.fishingStart()>=12){pause();}
            return;
        }
        if(now%20==0)openThroughout&=openWater(level,water);
        if(now-pig.fishingStart()>16&&now%30==0)
            level.sendParticles(ParticleTypes.FISHING,target.x,target.y,target.z,2,.15,0,.15,0);
        if(now>=biteAt){
            catchItems.addAll(rollCatch(level,pig,water,openThroughout));
            if(!catchItems.isEmpty())pig.earnCareerXp(1);
            pig.setFishingVisual(water,true);
            level.sendParticles(ParticleTypes.SPLASH,target.x,target.y,target.z,6,.18,.08,.18,.03);
            pig.playSound(SoundEvents.FISHING_BOBBER_SPLASH,.5F,1F);pig.playSound(SoundEvents.FISHING_BOBBER_RETRIEVE,.4F,1F);
        }
    }
    private void storeCatch(){
        if(!catchItems.isEmpty()&&pig.canStore(catchItems)){
            var owned=new ArrayList<>(catchItems);catchItems.clear();
            for(var item:owned)pig.backpack.addItem(item);
            pig.backpack.setChanged();
        }
    }
    private void deposit(long now){
        if(!pig.approachWorkstation()||now<depositAfter)return;
        depositAfter=now+40;
        if(!(level().getBlockEntity(pig.workstation()) instanceof Container barrel))return;
        boolean moved=false;
        // A second pass can deposit an already-caught item after the backpack makes room.
        for(int pass=0;pass<2;pass++){
            storeCatch();
            for(int slot=0;slot<pig.backpack.getContainerSize();slot++){
                var stack=pig.backpack.getItem(slot);if(stack.isEmpty())continue;
                var remaining=stack.copy();
                for(int i=0;i<barrel.getContainerSize()&&!remaining.isEmpty();i++){
                    if(!barrel.canPlaceItem(i,remaining))continue;
                    var existing=barrel.getItem(i);
                    if(!existing.isEmpty()&&!ItemStack.isSameItemSameTags(existing,remaining))continue;
                    int room=Math.min(barrel.getMaxStackSize(),remaining.getMaxStackSize())-existing.getCount();
                    int amount=Math.min(room,remaining.getCount());if(amount<=0)continue;
                    if(existing.isEmpty())barrel.setItem(i,remaining.split(amount));
                    else{existing.grow(amount);remaining.shrink(amount);}
                }
                if(remaining.getCount()!=stack.getCount()){pig.backpack.setItem(slot,remaining);moved=true;}
            }
        }
        if(moved){barrel.setChanged();pig.backpack.setChanged();pig.playSound(SoundEvents.BARREL_CLOSE,.45F,1F);}
        if(pig.backpack.isEmpty()&&catchItems.isEmpty()){unloading=false;approachUntil=now+200;pathAfter=0;}
    }
    private void findBank(long now){
        if(now<searchAfter)return;
        // Bound both standing-position and water checks; at most one path per attempt.
        int banks=0;
        for(int n=0;n<64&&banks<8&&cursor<SEARCH.size();n++){
            BlockPos p=pig.workstation().offset(SEARCH.get(cursor++));if(!bank(p))continue;
            banks++;
            for(var direction:Direction.Plane.HORIZONTAL){
                for(int drop=1;drop<=MAX_WATER_DROP;drop++)for(int distance:CAST_DISTANCES){
                var hook=p.relative(direction,distance).below(drop);
                if(!surface(hook)||!lineClear(p,hook))continue;
                var path=pig.getNavigation().createPath(p,0);
                if(pig.distanceToSqr(Vec3.atBottomCenterOf(p))<=.64||path!=null&&path.canReach()){
                    shore=p;water=hook;approachUntil=now+200;pathAfter=now+40;
                    if(path!=null)pig.getNavigation().moveTo(path,1);
                }else searchAfter=now+10;
                return;
                }
            }
        }
        if(cursor>=SEARCH.size()){cursor=0;searchAfter=now+200+pig.getRandom().nextInt(101);}
    }
    private boolean bank(BlockPos p){
        var level=level();if(!level.hasChunkAt(p)||!level.hasChunkAt(p.below()))return false;
        var floor=level.getBlockState(p.below());
        if(!floor.isFaceSturdy(level,p.below(),Direction.UP)||floor.is(Blocks.MAGMA_BLOCK)||floor.is(Blocks.CAMPFIRE)||floor.is(Blocks.SOUL_CAMPFIRE)||floor.is(Blocks.CACTUS))return false;
        if(!level.getFluidState(p).isEmpty())return false;
        return level.noCollision(pig,new AABB(p.getX()+.2,p.getY(),p.getZ()+.2,p.getX()+.8,p.getY()+.8,p.getZ()+.8));
    }
    private boolean surface(BlockPos p){
        if(p==null||!level().hasChunkAt(p))return false;
        var state=level().getBlockState(p);var fluid=state.getFluidState();
        return fluid.is(FluidTags.WATER)&&fluid.isSource()&&state.getCollisionShape(level(),p).isEmpty()
                &&(level().getBlockState(p.above()).isAir()||level().getBlockState(p.above()).is(Blocks.LILY_PAD));
    }
    private boolean lineClear(BlockPos from,BlockPos to){
        Vec3 start=Vec3.atBottomCenterOf(from).add(0,.7,0),end=floatPosition(to).add(0,.1,0);
        // Cast from the front of the mouth, not the body center behind the bank edge.
        Vec3 forward=new Vec3(end.x-start.x,0,end.z-start.z).normalize().scale(.25);
        return level().clip(new ClipContext(start.add(forward),end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,pig)).getType()==HitResult.Type.MISS;
    }
    public static Vec3 floatPosition(BlockPos p){return new Vec3(p.getX()+.5,p.getY()+.9,p.getZ()+.5);}
    /** Vanilla hook's 5 x 4 x 5 homogeneous-layer rule, without loading neighboring chunks. */
    public static boolean openWater(ServerLevel level,BlockPos center){
        int previous=0;
        for(int y=-1;y<=2;y++){
            int layer=0;
            for(var p:BlockPos.betweenClosed(center.offset(-2,y,-2),center.offset(2,y,2))){
                if(!level.hasChunkAt(p))return false;
                var state=level.getBlockState(p);var fluid=state.getFluidState();
                int kind=state.isAir()||state.is(Blocks.LILY_PAD)?2:fluid.is(FluidTags.WATER)&&fluid.isSource()&&state.getCollisionShape(level,p).isEmpty()?1:0;
                if(kind==0||layer!=0&&kind!=layer)return false;layer=kind;
            }
            if(layer==2&&previous==0||layer==1&&previous==2)return false;
            previous=layer;
        }
        return true;
    }
    public static List<ItemStack> rollCatch(ServerLevel level,PigVillager owner,BlockPos water,boolean open){
        // A non-spawned native-hook context keeps vanilla open-water predicates and loot modifiers.
        var hook=new FishingHook(EntityType.FISHING_BOBBER,level){@Override public boolean isOpenWaterFishing(){return open;}};
        hook.setPos(floatPosition(water));hook.setOwner(owner);
        var params=new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN,hook.position())
                .withParameter(LootContextParams.TOOL,new ItemStack(Items.FISHING_ROD))
                .withParameter(LootContextParams.THIS_ENTITY,hook).withParameter(LootContextParams.KILLER_ENTITY,owner)
                .withLuck(0).create(LootContextParamSets.FISHING);
        return level.getServer().getLootData().getLootTable(BuiltInLootTables.FISHING).getRandomItems(params);
    }
    public ListTag save(){var out=new ListTag();for(var item:catchItems)out.add(item.save(new CompoundTag()));return out;}
    public boolean unloading(){return unloading;}
    public void load(ListTag tag,boolean unloading){reset();depositAfter=0;this.unloading=unloading;catchItems.clear();for(var entry:tag){var item=ItemStack.of((CompoundTag)entry);if(!item.isEmpty())catchItems.add(item);}}
    public List<ItemStack> take(){var items=new ArrayList<>(catchItems);catchItems.clear();unloading=false;reset();return items;}
}
