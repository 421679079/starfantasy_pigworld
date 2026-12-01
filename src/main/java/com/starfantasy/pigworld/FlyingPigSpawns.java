package com.starfantasy.pigworld;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=PigWorldMod.ID)
public final class FlyingPigSpawns {
    public static int chanceDenominator(boolean bay){return bay?20:4;}
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        var level=event.getServer().getLevel(PigWorldMod.WORLD);
        if(level==null||level.getGameTime()%200!=0||!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING))return;
        for(var player:level.players()){
            if(player.isSpectator()||level.getEntitiesOfClass(FlyingPig.class,player.getBoundingBox().inflate(96,64,96)).size()>=4)continue;
            double angle=level.random.nextDouble()*Math.PI*2,distance=32+level.random.nextInt(41);
            int x=(int)Math.floor(player.getX()+Math.cos(angle)*distance),z=(int)Math.floor(player.getZ()+Math.sin(angle)*distance);
            var column=new BlockPos(x,64,z);if(!level.hasChunkAt(column))continue;
            int floor=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);var pos=new BlockPos(x,floor+6+level.random.nextInt(7),z);
            var biome=level.getBiome(pos);boolean bay=biome.is(PigWorldMod.id("coral_bay"));
            if(!bay&&!biome.is(PigWorldMod.id("berry_garden")))continue;
            if(level.random.nextInt(chanceDenominator(bay))!=0||!level.canSeeSky(pos)||!level.isEmptyBlock(pos))continue;
            spawnAt(level,pos);
        }
    }
    public static FlyingPig spawnAt(ServerLevel level,BlockPos pos){
        FlyingPig pig=PigWorldEntities.FLYING.get().create(level);pig.moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,level.random.nextFloat()*360,0);
        if(pos.getY()>level.getMaxBuildHeight()-4||!level.noCollision(pig)||level.containsAnyLiquid(pig.getBoundingBox()))return null;
        pig.finalizeSpawn(level,level.getCurrentDifficultyAt(pos),MobSpawnType.NATURAL,null,null);
        return level.addFreshEntity(pig)?pig:null;
    }
}
