package com.starfantasy.pigworld;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Pig rig with undead traits and vanilla persistent, group retaliation. */
public final class ZombiePig extends Pig implements NeutralMob {
    private int angerTime;
    private UUID angerTarget;

    public ZombiePig(EntityType<? extends Pig> type,Level level){super(type,level);}
    public static AttributeSupplier.Builder attributes(){
        return Pig.createAttributes().add(Attributes.MAX_HEALTH,40)
            .add(Attributes.ATTACK_DAMAGE,12).add(Attributes.FOLLOW_RANGE,35);
    }
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(2,new MeleeAttackGoal(this,1.2,false));
        goalSelector.addGoal(7,new WaterAvoidingRandomStrollGoal(this,1));
        goalSelector.addGoal(8,new LookAtPlayerGoal(this,Player.class,8));
        goalSelector.addGoal(8,new RandomLookAroundGoal(this));
        targetSelector.addGoal(1,new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,10,true,false,this::isAngryAt));
        targetSelector.addGoal(3,new ResetUniversalAngerTargetGoal<>(this,true));
    }
    @Override protected void customServerAiStep(){
        updatePersistentAnger((ServerLevel)level(),true);
        super.customServerAiStep();
    }
    @Override public int getRemainingPersistentAngerTime(){return angerTime;}
    @Override public void setRemainingPersistentAngerTime(int ticks){angerTime=ticks;}
    @Override public UUID getPersistentAngerTarget(){return angerTarget;}
    @Override public void setPersistentAngerTarget(UUID target){angerTarget=target;}
    @Override public void startPersistentAngerTimer(){angerTime=(20+random.nextInt(20))*20;}
    @Override public void addAdditionalSaveData(CompoundTag tag){super.addAdditionalSaveData(tag);addPersistentAngerSaveData(tag);}
    @Override public void readAdditionalSaveData(CompoundTag tag){super.readAdditionalSaveData(tag);readPersistentAngerSaveData(level(),tag);}
    @Override public MobType getMobType(){return MobType.UNDEAD;}
    @Override public boolean isInvulnerableTo(DamageSource source){
        return MineralPigMining.protectedFromMining(this)||super.isInvulnerableTo(source);
    }
    @Override public void setSecondsOnFire(int seconds){
        if(!MineralPigMining.protectedFromMining(this))super.setSecondsOnFire(seconds);
    }
    @Override public boolean isFood(ItemStack stack){return false;}
    @Override public boolean canFallInLove(){return false;}
    @Override public Pig getBreedOffspring(ServerLevel level,AgeableMob other){return null;}
    @Override public boolean isSaddleable(){return false;}
    @Override public InteractionResult mobInteract(Player player,InteractionHand hand){return InteractionResult.PASS;}
    @Override protected boolean shouldDropLoot(){return true;}
    @Override protected SoundEvent getAmbientSound(){return isAngry()?SoundEvents.ZOMBIFIED_PIGLIN_ANGRY:SoundEvents.PIG_AMBIENT;}
    // Pig.thunderHit would convert this entity to a zombified piglin.
    @Override public void thunderHit(ServerLevel level,LightningBolt lightning){
        if(!isInvulnerableTo(damageSources().lightningBolt())){
            setSecondsOnFire(8);
            hurt(damageSources().lightningBolt(),5);
        }
    }
}
