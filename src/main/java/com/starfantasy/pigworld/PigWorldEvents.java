package com.starfantasy.pigworld;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = PigWorldMod.ID)
public final class PigWorldEvents {
    private static boolean natural(MobSpawnType type) {
        return type == MobSpawnType.NATURAL || type == MobSpawnType.CHUNK_GENERATION;
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void placement(MobSpawnEvent.SpawnPlacementCheck event) {
        if (event.getLevel().getLevel().dimension().equals(PigWorldMod.WORLD)
                && natural(event.getSpawnType()) && !PigWorldEntities.isGardenPig(event.getEntityType())) {
            event.setResult(Event.Result.DENY);
        }
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void finalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (event.getLevel().getLevel().dimension().equals(PigWorldMod.WORLD)
                && natural(event.getSpawnType()) && !PigWorldEntities.isGardenPig(event.getEntity().getType())) {
            event.setSpawnCancelled(true);
        }
    }
}
