package com.starfantasy.pigworld;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** A weightless, non-pushing giant. World loading is owned by CosmosPigLifecycle. */
public final class CosmosPig extends Pig {
    public static final float SCALE=100;
    public static final float LIGHTNING_SCALE=2.5F;
    public static final float LIGHTNING_SPACING=2F;
    public static final float ARRIVAL_SCALE=SCALE/20F;
    public static final int INTRO_TICKS=440;
    public static final int DESCENT_TICKS=380;
    public static final float WALK_ANIMATION_SPEED=.25F;
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(CosmosPig.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> FLOOR=SynchedEntityData.defineId(CosmosPig.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> WALKING=SynchedEntityData.defineId(CosmosPig.class,EntityDataSerializers.BOOLEAN);
    private double homeX,homeZ,hoverY;
    private CompoundTag previousWeather;
    private Vec3 facingTarget;
    private float visualAge=Float.NaN;
    public CosmosPig(EntityType<? extends Pig> type,Level level){
        super(type,level);noPhysics=true;setNoGravity(true);setPersistenceRequired();setInvulnerable(true);setHealth(1_000_000F);
    }
    public static AttributeSupplier.Builder attributes(){return Pig.createAttributes().add(Attributes.MAX_HEALTH,1_000_000).add(Attributes.KNOCKBACK_RESISTANCE,1).add(Attributes.FOLLOW_RANGE,64);}
    @Override protected void defineSynchedData(){super.defineSynchedData();entityData.define(START,-1L);entityData.define(FLOOR,0F);entityData.define(WALKING,false);}
    @Override protected void registerGoals(){}
    public boolean initialized(){return entityData.get(START)>=0;}
    public long startTick(){return entityData.get(START);}
    public Vec3 anchor(){return new Vec3(homeX,entityData.get(FLOOR),homeZ);}
    public float age(float partial){return !Float.isNaN(visualAge)?visualAge:initialized()?(float)(level().getGameTime()-startTick())+partial:-1;}
    public void visualAge(float value){if(level().isClientSide)visualAge=value;}
    public boolean introducing(){return initialized()&&age(0)<INTRO_TICKS;}
    public static float smooth(float from,float to,float value){float a=Mth.clamp((value-from)/(to-from),0,1);return a*a*(3-2*a);}
    public static double descentY(double floor,float age){return floor+Mth.lerp(smooth(160,DESCENT_TICKS,age),73.2*ARRIVAL_SCALE,2.3*ARRIVAL_SCALE);}
    public double portalY(){return entityData.get(FLOOR)+73*ARRIVAL_SCALE;}
    /** Only called at server END, after the 5x5 lease has loaded the footprint. */
    public void beginIntroduction(){
        if(initialized()||!(level() instanceof ServerLevel level))return;
        homeX=getX();homeZ=getZ();double floor=Math.max(getY(),surface());entityData.set(FLOOR,(float)floor);entityData.set(START,level.getGameTime());
        setPos(homeX,descentY(floor,0),homeZ);hoverY=floor+2.3*ARRIVAL_SCALE;
        if(level.dimensionType().hasSkyLight()&&!level.dimensionType().hasCeiling()){
            var data=(net.minecraft.world.level.storage.ServerLevelData)level.getLevelData();previousWeather=new CompoundTag();
            previousWeather.putBoolean("Rain",data.isRaining());previousWeather.putBoolean("Thunder",data.isThundering());
            previousWeather.putInt("RainTime",data.getRainTime());previousWeather.putInt("ThunderTime",data.getThunderTime());previousWeather.putInt("ClearTime",data.getClearWeatherTime());
            maintainWeather();
        }
    }
    public void maintainWeather(){
        if(previousWeather==null||!isAlive()||!(level() instanceof ServerLevel level))return;
        var data=(net.minecraft.world.level.storage.ServerLevelData)level.getLevelData();
        if(!data.isRaining()||!data.isThundering()||data.getClearWeatherTime()>0||data.getRainTime()<40||data.getThunderTime()<40)
            level.setWeatherParameters(0,1200,true,true);
    }
    public void restoreWeather(){
        if(previousWeather==null||!(level() instanceof ServerLevel level))return;
        var d=(net.minecraft.world.level.storage.ServerLevelData)level.getLevelData();d.setRaining(previousWeather.getBoolean("Rain"));d.setThundering(previousWeather.getBoolean("Thunder"));
        d.setRainTime(previousWeather.getInt("RainTime"));d.setThunderTime(previousWeather.getInt("ThunderTime"));d.setClearWeatherTime(previousWeather.getInt("ClearTime"));previousWeather=null;
    }
    private double surface(){
        var level=(ServerLevel)level();int height=level.getMinBuildHeight()+1;
        int radius=Mth.ceil(SCALE*.45F);
        for(int x:new int[]{-radius,0,radius})for(int z:new int[]{-radius,0,radius}){
            int bx=Mth.floor(getX())+x,bz=Mth.floor(getZ())+z;if(level.hasChunk(bx>>4,bz>>4))height=Math.max(height,level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,bx,bz));
        }
        return height;
    }
    @Override public void tick(){
        noPhysics=true;setNoGravity(true);super.tick();clearFire();setAirSupply(getMaxAirSupply());
        if(level().isClientSide){yBodyRot=getYRot();yHeadRot=getYRot();return;}
        if(!initialized())return;
        if(isDeadOrDying()){setDeltaMovement(Vec3.ZERO);return;}
        if(introducing()){setPos(homeX,descentY(entityData.get(FLOOR),age(0)),homeZ);if(facingTarget!=null)face(facingTarget);setDeltaMovement(Vec3.ZERO);return;}
        if(tickCount%20==0)hoverY=surface()+2.3*ARRIVAL_SCALE;
        setPos(getX(),getY()+Mth.clamp((hoverY-getY())*.045,-.12,.18),getZ());
        if(facingTarget!=null)face(facingTarget);
        setDeltaMovement(Vec3.ZERO);
    }
    /** Called only by the dimension encounter at server END. */
    public void pursue(Vec3 target){
        double dx=target.x-getX(),dz=target.z-getZ(),distance=Math.hypot(dx,dz);
        if(distance<=1){stopPursuit();return;}double step=Math.min(1,distance-1);entityData.set(WALKING,true);
        setPos(getX()+dx/distance*step,getY(),getZ()+dz/distance*step);
    }
    public void stopPursuit(){entityData.set(WALKING,false);}
    public boolean pursuing(){return entityData.get(WALKING)&&initialized()&&!introducing()&&isAlive();}
    public void face(Vec3 target){
        facingTarget=target;
        var d=target.subtract(getBoundingBox().getCenter());setXRot(0);if(d.x*d.x+d.z*d.z<1e-8)return;
        setYRot((float)Math.toDegrees(Math.atan2(-d.x,d.z)));
        yBodyRot=getYRot();yHeadRot=getYRot();
    }
    @Override public void travel(Vec3 input){setDeltaMovement(Vec3.ZERO);}
    @Override public boolean hurt(DamageSource source,float amount){return source.is(DamageTypes.GENERIC_KILL)&&super.hurt(source,amount);}
    @Override public boolean isInvulnerableTo(DamageSource source){return !source.is(DamageTypes.GENERIC_KILL);}
    @Override public boolean canBeAffected(MobEffectInstance effect){return false;}
    @Override public boolean causeFallDamage(float distance,float multiplier,DamageSource source){return false;}
    @Override public void thunderHit(ServerLevel level,LightningBolt bolt){}
    @Override public boolean ignoreExplosion(){return true;}
    @Override public boolean isPushable(){return false;}
    @Override public void push(Entity other){}
    @Override public boolean canCollideWith(Entity other){return false;}
    @Override public boolean isPickable(){return true;}
    @Override public boolean shouldRenderAtSqrDistance(double distance){return distance<1024D*1024;}
    @Override public boolean removeWhenFarAway(double distance){return false;}
    @Override public boolean isFood(ItemStack stack){return false;}
    @Override public boolean canFallInLove(){return false;}
    @Override public boolean canMate(Animal other){return false;}
    @Override public void setAge(int age){super.setAge(0);}
    @Override public Pig getBreedOffspring(ServerLevel level,AgeableMob other){return null;}
    @Override public InteractionResult mobInteract(Player player,InteractionHand hand){return InteractionResult.PASS;}
    /** Detached client render proxy, never inserted into a world. */
    public void applyRenderSnapshot(long start,Vec3 anchor,Vec3 position,float yaw,float pitch,boolean walking){
        entityData.set(START,start);entityData.set(FLOOR,(float)anchor.y);homeX=anchor.x;homeZ=anchor.z;setPos(position);xo=position.x;yo=position.y;zo=position.z;setYRot(yaw);setXRot(pitch);xRotO=pitch;yRotO=yaw;yBodyRot=yaw;yBodyRotO=yaw;yHeadRot=yaw;yHeadRotO=yaw;
        entityData.set(WALKING,walking);
    }
    @Override public void addAdditionalSaveData(CompoundTag tag){
        super.addAdditionalSaveData(tag);tag.putLong("CosmosStart",startTick());tag.putDouble("CosmosHomeX",homeX);tag.putDouble("CosmosHomeZ",homeZ);tag.putFloat("CosmosFloor",entityData.get(FLOOR));
        if(previousWeather!=null)tag.put("CosmosWeather",previousWeather.copy());
    }
    @Override public void readAdditionalSaveData(CompoundTag tag){
        super.readAdditionalSaveData(tag);entityData.set(START,tag.contains("CosmosStart")?tag.getLong("CosmosStart"):-1L);entityData.set(FLOOR,tag.getFloat("CosmosFloor"));
        homeX=tag.getDouble("CosmosHomeX");homeZ=tag.getDouble("CosmosHomeZ");hoverY=getY();
        previousWeather=tag.contains("CosmosWeather")?tag.getCompound("CosmosWeather").copy():null;noPhysics=true;setNoGravity(true);
    }
}
