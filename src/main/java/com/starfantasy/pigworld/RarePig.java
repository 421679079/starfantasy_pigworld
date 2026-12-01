package com.starfantasy.pigworld;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.Level;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.effect.*;
import net.minecraft.nbt.CompoundTag;

public final class RarePig extends Pig {
    private boolean combatInitialized;
    public boolean apocalyptium(){return getType()==PigWorldEntities.APOCALYPTIUM.get();}
    public RarePig(EntityType<? extends Pig> type,Level level){
        super(type,level);
        if(type==PigWorldEntities.APOCALYPTIUM.get())((PigAttributeLimits)getAttribute(Attributes.ARMOR)).pigworld$minimumMaximum(32);
    }
    private static ArmorMaterials material(EntityType<?> type){
        if(type==PigWorldEntities.RAINBOW.get())return ArmorMaterials.NETHERITE;
        var mineral=PigMineral.of(type);
        return mineral==PigMineral.GOLD?ArmorMaterials.GOLD:mineral==PigMineral.DIAMOND?ArmorMaterials.DIAMOND:mineral==PigMineral.NETHERITE?ArmorMaterials.NETHERITE:ArmorMaterials.IRON;
    }
    private static double armor(EntityType<?> type){
        if(type==PigWorldEntities.APOCALYPTIUM.get())return 32;
        int total=0;for(var slot:ArmorItem.Type.values())total+=material(type).getDefenseForType(slot);
        return total;
    }
    private static double toughness(EntityType<?> type){return type==PigWorldEntities.APOCALYPTIUM.get()?16:material(type).getToughness()*ArmorItem.Type.values().length;}
    public static AttributeSupplier.Builder attributes(EntityType<?> type){
        var builder=Pig.createAttributes().add(Attributes.ARMOR,armor(type)).add(Attributes.ARMOR_TOUGHNESS,toughness(type));
        if(type==PigWorldEntities.RAINBOW.get())builder.add(Attributes.MAX_HEALTH,20);
        if(type==PigWorldEntities.APOCALYPTIUM.get())builder.add(Attributes.MAX_HEALTH,100).add(Attributes.KNOCKBACK_RESISTANCE,1);
        return builder;
    }
    @Override public void onAddedToWorld(){
        super.onAddedToWorld();
        if(level().isClientSide||combatInitialized)return;
        combatInitialized=true;
        // New mutations copy vanilla pig NBT. Set their species attributes once,
        // preserving modifiers/wounds; normal reloads never reapply removed effects.
        boolean full=getHealth()>=getMaxHealth();
        getAttribute(Attributes.ARMOR).setBaseValue(armor(getType()));
        getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(toughness(getType()));
        if(getType()==PigWorldEntities.RAINBOW.get()||apocalyptium()){
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(apocalyptium()?100:20);
            if(apocalyptium())getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
            if(full)setHealth(getMaxHealth());
            addEffect(new MobEffectInstance(MobEffects.REGENERATION,MobEffectInstance.INFINITE_DURATION,apocalyptium()?3:0));
        }
    }
    @Override public boolean isInvulnerableTo(DamageSource source){
        return apocalyptium()&&(source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)||source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE)||source.is(net.minecraft.world.damagesource.DamageTypes.MAGIC))||super.isInvulnerableTo(source);
    }
    @Override public boolean ignoreExplosion(){return apocalyptium()||super.ignoreExplosion();}
    @Override public void addAdditionalSaveData(CompoundTag tag){super.addAdditionalSaveData(tag);tag.putBoolean("PigCombatInitialized",combatInitialized);}
    @Override public void readAdditionalSaveData(CompoundTag tag){
        combatInitialized=tag.getBoolean("PigCombatInitialized");
        // A newly mutating vanilla pig may omit its untouched 10 HP attribute.
        if(!combatInitialized&&(getType()==PigWorldEntities.RAINBOW.get()||apocalyptium()))getAttribute(Attributes.MAX_HEALTH).setBaseValue(10);
        super.readAdditionalSaveData(tag);
    }
    @Override public Pig getBreedOffspring(ServerLevel level,AgeableMob other){return EntityType.PIG.create(level);}
    // Young pigs can drop minerals. The loot table handles the adult-only pork drop.
    @Override protected boolean shouldDropLoot(){return true;}
    @Override protected void dropCustomDeathLoot(DamageSource source,int looting,boolean recentlyHit){
        super.dropCustomDeathLoot(source,looting,recentlyHit);
        if(getType()==PigWorldEntities.RAINBOW.get())for(var mineral:PigMineral.values())dropMineral(mineral,looting);
        else{var mineral=PigMineral.of(getType());if(mineral!=null)dropMineral(mineral,looting);}
    }
    private void dropMineral(PigMineral mineral,int looting){
        int count=mineral.count(random,looting),limit=mineral.item.getMaxStackSize();
        while(count>0){int stack=Math.min(count,limit);spawnAtLocation(new ItemStack(mineral.item,stack));count-=stack;}
    }
}
