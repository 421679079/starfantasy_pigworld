package com.starfantasy.pigworld;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

public final class FlyingPig extends Pig {
    private static final EntityDataAccessor<Long> HAPPY_UNTIL=SynchedEntityData.defineId(FlyingPig.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> AIRBORNE=SynchedEntityData.defineId(FlyingPig.class,EntityDataSerializers.BOOLEAN);
    public static final int HAPPY_DURATION=600;
    private static final EntityDataAccessor<java.util.Optional<UUID>> OWNER=SynchedEntityData.defineId(FlyingPig.class,EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<String> OWNER_NAME=SynchedEntityData.defineId(FlyingPig.class,EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> MODE=SynchedEntityData.defineId(FlyingPig.class,EntityDataSerializers.INT);
    public enum Mode { STAY, FOLLOW }
    boolean transferring;
    long nextEntryAttempt;
    private UUID friend;
    private boolean ridePermit;
    private Vec3 destination;
    private int nextDestination;
    private int verticalInput;
    private double configuredMovementSpeed=Double.NaN;
    public FlyingPig(EntityType<? extends Pig> type,Level level){super(type,level);setNoGravity(true);}
    @Override public void onAddedToWorld(){
        super.onAddedToWorld();
        if(!level().isClientSide){configuredMovementSpeed=Double.NaN;refreshConfiguredMovementSpeed();}
    }
    private void refreshConfiguredMovementSpeed(){
        double speed=PigWorldConfig.FLYING_PIG_MOVEMENT_SPEED.get();
        if(Double.compare(speed,configuredMovementSpeed)!=0){
            getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(speed);
            configuredMovementSpeed=speed;
        }
    }
    @Override protected void defineSynchedData(){super.defineSynchedData();entityData.define(HAPPY_UNTIL,0L);entityData.define(AIRBORNE,true);entityData.define(OWNER,java.util.Optional.empty());entityData.define(OWNER_NAME,"");entityData.define(MODE,Mode.FOLLOW.ordinal());}
    @Override protected void registerGoals(){goalSelector.addGoal(0,new LookAtPlayerGoal(this,Player.class,8));goalSelector.addGoal(1,new RandomLookAroundGoal(this));}
    @Override public boolean isFood(ItemStack stack){return false;}
    @Override public boolean canFallInLove(){return false;}
    @Override public boolean canMate(Animal other){return false;}
    @Override public void setAge(int age){super.setAge(0);}
    @Override @Nullable public Pig getBreedOffspring(ServerLevel level,AgeableMob other){return null;}
    public boolean isHappy(){return isTamed()||entityData.get(HAPPY_UNTIL)>level().getGameTime();}
    public boolean flyingPose(){return entityData.get(AIRBORNE);}
    @Override public boolean removeWhenFarAway(double distance){return !isTamed();}
    public boolean canMount(Player player){return isAlive()&&!isVehicle()&&isHappy()&&(isTamed()||(ridePermit&&player.getUUID().equals(friend)));}
    public boolean isTamed(){return entityData.get(OWNER).isPresent();}
    @Nullable public UUID ownerId(){return entityData.get(OWNER).orElse(null);}
    public String ownerName(){return entityData.get(OWNER_NAME);}
    private static Mode modeFromId(int id){return id==Mode.STAY.ordinal()?Mode.STAY:Mode.FOLLOW;}
    public Mode mode(){return modeFromId(entityData.get(MODE));}
    public void setMode(Mode value){entityData.set(MODE,value.ordinal());destination=null;setDeltaMovement(Vec3.ZERO);}
    public void tame(Player owner){entityData.set(OWNER,java.util.Optional.of(owner.getUUID()));entityData.set(OWNER_NAME,owner.getGameProfile().getName());setMode(Mode.FOLLOW);setPersistenceRequired();}
    public double flightSpeed(){return getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)*4.5;}
    public void setFlightInput(int value){verticalInput=Mth.clamp(value,-1,1);}
    public int flightInput(){return verticalInput;}
    @Override public InteractionResult mobInteract(Player player,InteractionHand hand){
        ItemStack stack=player.getItemInHand(hand);
        if(isTamed()&&player.isSecondaryUseActive()&&player.getUUID().equals(ownerId())){
            if(!level().isClientSide){
                Mode next = mode() == Mode.FOLLOW ? Mode.STAY : Mode.FOLLOW;
                setMode(next);
                player.displayClientMessage(Component.translatable("flying_pig.starfantasy_pigworld.mode_" + next.name().toLowerCase(java.util.Locale.ROOT), getName()), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if(stack.is(Items.CARROT)&&isAlive()){
            if(!level().isClientSide){
                if(!player.getAbilities().instabuild)stack.shrink(1);
                if(isHappy()){
                    var speed=getEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED);
                    int amplifier=speed==null?0:Math.min(1,speed.getAmplifier()+1);
                    // Do not weaken a stronger effect supplied by another system.
                    if(speed==null||speed.getAmplifier()<=1){removeEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED);addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED,1200,amplifier));}
                }
                if(!isTamed()){friend=player.getUUID();ridePermit=true;entityData.set(HAPPY_UNTIL,level().getGameTime()+HAPPY_DURATION);}
                setPersistenceRequired();level().broadcastEntityEvent(this,(byte)18);
                awardInteraction(player,"feed_flying_pig");
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if((isTamed()||stack.isEmpty())&&!player.isSecondaryUseActive()){
            if(hand==InteractionHand.MAIN_HAND&&player.getOffhandItem().is(Items.CARROT))return InteractionResult.PASS;
            if(!level().isClientSide){
                if(canMount(player)&&player.startRiding(this)){
                    ridePermit=false;destination=null;awardInteraction(player,"ride_flying_pig");
                }
                else player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.feed_flying"),true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return InteractionResult.PASS;
    }
    private static void awardInteraction(Player player,String path){
        if(player.level().dimension().equals(PigWorldMod.WORLD)&&player instanceof ServerPlayer serverPlayer){
            var advancement=serverPlayer.server.getAdvancements().getAdvancement(PigWorldMod.id(path));
            if(advancement!=null)serverPlayer.getAdvancements().award(advancement,"completed");
        }
    }
    @Override @Nullable public LivingEntity getControllingPassenger(){return getFirstPassenger() instanceof Player p?p:null;}
    @Override protected void removePassenger(Entity passenger){
        super.removePassenger(passenger);
        if(!level().isClientSide&&!transferring){if(!isTamed()){ridePermit=false;entityData.set(HAPPY_UNTIL,0L);}verticalInput=0;destination=null;}
        passenger.fallDistance=0;
    }
    @Override public double getPassengersRidingOffset(){return flyingPose()?1.0:.8;}
    @Override public boolean causeFallDamage(float distance,float multiplier,DamageSource source){return false;}
    @Override public void die(DamageSource source){super.die(source);ejectPassengers();setNoGravity(false);}

    private static boolean carrot(Player player){return player.getMainHandItem().is(Items.CARROT)||player.getOffhandItem().is(Items.CARROT);}
    @Override protected void customServerAiStep(){
        super.customServerAiStep();
        if(tickCount%20==0)refreshConfiguredMovementSpeed();
        if(!isAlive())return;
        setNoGravity(true);fallDistance=0;
        if(transferring){setDeltaMovement(Vec3.ZERO);return;}
        if(tickCount%5==0){int floor=level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,getBlockX(),getBlockZ());entityData.set(AIRBORNE,getY()>floor+.35||isVehicle());}
        if(isVehicle()){FlyingPigTravel.requestEntry(this);return;}
        if(isNoAi())return;
        boolean tamed = isTamed();
        if(tamed&&mode()==Mode.STAY){setDeltaMovement(Vec3.ZERO);destination=null;return;}
        Player follow=tamed?level().getPlayerByUUID(ownerId()):(isHappy()&&friend!=null?level().getPlayerByUUID(friend):null);
        if(follow!=null&&(!follow.isAlive()||follow.isSpectator()))follow=null;
        if(tamed){
            if(follow==null){setDeltaMovement(Vec3.ZERO);destination=null;return;}
            entityData.set(OWNER_NAME,follow.getGameProfile().getName());
            if(distanceToSqr(follow)>144&&tickCount%20==0)FlyingPigTravel.requestFollow(this,follow);
        }else if(follow==null||distanceToSqr(follow)>32*32){
            follow=level().players().stream().filter(p->!p.isSpectator()&&p.isAlive()&&carrot(p)&&distanceToSqr(p)<16*16)
                .min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        }
        if(follow!=null){
            double dx=getX()-follow.getX(),dz=getZ()-follow.getZ();double distance=Math.sqrt(dx*dx+dz*dz);
            double x=follow.getX()+(distance>.1?dx/distance*1.5:1.5),z=follow.getZ()+(distance>.1?dz/distance*1.5:0);
            int floor=level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,(int)Math.floor(x),(int)Math.floor(z));
            boolean water=!level().getFluidState(net.minecraft.core.BlockPos.containing(x,floor-1,z)).isEmpty();
            double y=tamed?follow.getY()+.3:(water?Math.max(floor+1.0,follow.getY()+.3):floor+.02);
            // The heightmap can place the treetops far above the carrot holder.
            if(y>follow.getY()+3)y=follow.getY()+1;
            destination=new Vec3(x,y,z);
        }else if(destination==null||tickCount>=nextDestination||position().distanceToSqr(destination)<1){
            double x=getX()+random.nextInt(25)-12,z=getZ()+random.nextInt(25)-12;
            if(!level().hasChunkAt(net.minecraft.core.BlockPos.containing(x,getY(),z)))return;
            int floor=level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,(int)Math.floor(x),(int)Math.floor(z));
            destination=new Vec3(x,Math.min(level().getMaxBuildHeight()-4,floor+4+random.nextInt(7)),z);nextDestination=tickCount+100+random.nextInt(100);
        }
        if(destination!=null){
            Vec3 difference=destination.subtract(position());
            Vec3 desired=difference.length()<.15?Vec3.ZERO:difference.normalize().scale(getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)*(follow==null?.5:.7));
            if(!level().noCollision(this,getBoundingBox().move(desired.scale(4)))){
                desired=new Vec3(0,.12,0);if(!level().noCollision(this,getBoundingBox().move(0,.7,0)))desired=Vec3.ZERO;
                if(follow==null)destination=null;
            }
            setDeltaMovement(getDeltaMovement().lerp(desired,.18));
            if(getDeltaMovement().horizontalDistanceSqr()>.001){setYRot((float)(Mth.atan2(-getDeltaMovement().x,getDeltaMovement().z)*180/Math.PI));yBodyRot=getYRot();}
        }
    }
    @Override public void travel(Vec3 input){
        if(!isAlive()){super.travel(input);return;}
        if(getControllingPassenger() instanceof Player player){
            setYRot(player.getYRot());setXRot(player.getXRot()*.25F);yBodyRot=getYRot();yHeadRot=getYRot();
            if(isControlledByLocalInstance()){
                Vec3 horizontal=new Vec3(player.xxa*.7,0,player.zza);
                if(horizontal.lengthSqr()>1)horizontal=horizontal.normalize();
                horizontal=horizontal.scale(flightSpeed()).yRot(-getYRot()*Mth.DEG_TO_RAD);
                Vec3 desired=new Vec3(horizontal.x,verticalInput*flightSpeed()*.75,horizontal.z);
                setDeltaMovement(getDeltaMovement().lerp(desired,.28));move(MoverType.SELF,getDeltaMovement());
            }
        }else if(!level().isClientSide){
            if(isNoAi())setDeltaMovement(Vec3.ZERO);
            move(MoverType.SELF,getDeltaMovement());
        }
        fallDistance=0;calculateEntityAnimation(true);
    }
    @Override public void addAdditionalSaveData(CompoundTag tag){
        super.addAdditionalSaveData(tag);if(isTamed()){tag.putUUID("Owner",ownerId());tag.putString("OwnerName",ownerName());}tag.putInt("BehaviorMode",mode().ordinal());tag.putLong("HappyUntil",entityData.get(HAPPY_UNTIL));tag.putBoolean("RidePermit",ridePermit);if(friend!=null)tag.putUUID("Friend",friend);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag){
        super.readAdditionalSaveData(tag);
        entityData.set(OWNER,tag.hasUUID("Owner")?java.util.Optional.of(tag.getUUID("Owner")):java.util.Optional.empty());
        entityData.set(OWNER_NAME,tag.getString("OwnerName"));
        Mode savedMode = tag.contains("BehaviorMode", Tag.TAG_ANY_NUMERIC) ? modeFromId(tag.getInt("BehaviorMode")) : Mode.FOLLOW;
        entityData.set(MODE, savedMode.ordinal());
        setAge(0);entityData.set(HAPPY_UNTIL,tag.getLong("HappyUntil"));ridePermit=tag.getBoolean("RidePermit");friend=tag.hasUUID("Friend")?tag.getUUID("Friend"):null;setNoGravity(true);
    }
}
