package com.starfantasy.pigworld;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=PigWorldMod.ID)
public final class WorldPigSaddles {
    private static final String SEEN="starfantasy_pigworld:saddle_birth_checked";
    private static final String DEFAULT="starfantasy_pigworld:default_saddle";
    public static boolean hasDefaultSaddle(Pig pig){return pig.getPersistentData().getBoolean(DEFAULT);}
    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void join(EntityJoinLevelEvent event){
        if(!(event.getLevel() instanceof ServerLevel level)||!(event.getEntity() instanceof Pig pig)
            ||(pig.getType()!=EntityType.PIG&&!(pig instanceof RarePig)))return;
        boolean seen=pig.getPersistentData().getBoolean(SEEN);
        pig.getPersistentData().putBoolean(SEEN,true);
        if(!seen&&!event.loadedFromDisk()&&level.dimension().equals(PigWorldMod.WORLD)&&!pig.isSaddled()){
            pig.equipSaddle(null);pig.getPersistentData().putBoolean(DEFAULT,true);
        }
    }
    private WorldPigSaddles(){}
}
