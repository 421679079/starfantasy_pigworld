package com.starfantasy.pigworld;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.level.*;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

/** Cancel actions before drops/consumption; the Level guard also stops fire and fluid changes. */
@Mod.EventBusSubscriber(modid=PigWorldMod.ID)
public final class StarSpringProtection {
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void breakBlock(BlockEvent.BreakEvent event) {
        if(event.getLevel() instanceof Level level&&StarSpringSite.protectedAt(level,event.getPos()))event.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void place(BlockEvent.EntityPlaceEvent event) {
        if(!(event.getLevel() instanceof Level level))return;
        if(StarSpringSite.protectedAt(level,event.getPos()))event.setCanceled(true);
        if(event instanceof BlockEvent.EntityMultiPlaceEvent multi)
            for(var snapshot:multi.getReplacedBlockSnapshots())if(StarSpringSite.protectedAt(level,snapshot.getPos()))event.setCanceled(true);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void use(PlayerInteractEvent.RightClickBlock event) {
        var level=event.getLevel();var pos=event.getPos();
        if(StarSpringSite.protectedAt(level,pos)||(event.getFace()!=null&&StarSpringSite.protectedAt(level,pos.relative(event.getFace())))){
            event.setCanceled(true);event.setCancellationResult(InteractionResult.FAIL);
        }
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void explosion(ExplosionEvent.Detonate event) {
        event.getAffectedBlocks().removeIf(p->StarSpringSite.protectedAt(event.getLevel(),p));
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void piston(PistonEvent.Pre event) {
        if(!(event.getLevel() instanceof Level level))return;
        // Includes the source, destination, sticky pulls and the furthest pushed block.
        var dir=event.getDirection();
        for(int n=-1;n<=13;n++)if(StarSpringSite.protectedAt(level,event.getPos().relative(dir,n))){event.setCanceled(true);return;}
        var helper=event.getStructureHelper();
        if(helper!=null&&helper.resolve()){
            for(var pos:helper.getToPush())if(StarSpringSite.protectedAt(level,pos)||StarSpringSite.protectedAt(level,pos.relative(dir))||StarSpringSite.protectedAt(level,pos.relative(dir.getOpposite()))){event.setCanceled(true);return;}
            for(var pos:helper.getToDestroy())if(StarSpringSite.protectedAt(level,pos)){event.setCanceled(true);return;}
        }
    }
    private StarSpringProtection(){}
}
