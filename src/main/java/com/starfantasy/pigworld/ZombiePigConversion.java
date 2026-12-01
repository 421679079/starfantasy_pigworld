package com.starfantasy.pigworld;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.ForgeEventFactory;

public final class ZombiePigConversion {
    public static void convert(Pig source,ServerLevel level){
        var type=PigWorldEntities.ZOMBIE.get();
        if(!source.isAlive()||!ForgeEventFactory.canLivingConvert(source,type,ticks->{}))return;
        var zombie=type.create(level);
        if(zombie==null)return;
        zombie.copyPosition(source);
        zombie.setAge(source.getAge());
        zombie.setNoAi(source.isNoAi());
        zombie.setNoGravity(source.isNoGravity());
        zombie.setSilent(source.isSilent());
        zombie.setInvulnerable(source.isInvulnerable());
        zombie.setCustomName(source.getCustomName());
        zombie.setCustomNameVisible(source.isCustomNameVisible());
        zombie.setPersistenceRequired();
        MineralPigMining.protectForTicks(zombie,20);
        // Use the new species' 40 HP attributes, never load the old pig's attribute NBT.
        if(!level.addFreshEntity(zombie))return;
        var holder=source.getLeashHolder();
        if(holder!=null){source.dropLeash(true,false);zombie.setLeashedTo(holder,true);}
        if(source.isSaddled()&&!WorldPigSaddles.hasDefaultSaddle(source))source.spawnAtLocation(Items.SADDLE);
        source.discard();
        ForgeEventFactory.onLivingConvert(source,zombie);
    }
    private ZombiePigConversion(){}
}
