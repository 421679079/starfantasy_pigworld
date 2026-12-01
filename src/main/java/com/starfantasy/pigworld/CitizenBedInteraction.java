package com.starfantasy.pigworld;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = PigWorldMod.ID)
public final class CitizenBedInteraction {
    @SubscribeEvent public static void wakeCitizen(PlayerInteractEvent.RightClickBlock event) {
        var level = event.getLevel();
        var state = level.getBlockState(event.getPos());
        if (!(state.getBlock() instanceof BedBlock)) return;
        var head = state.getValue(BedBlock.PART) == BedPart.HEAD ? event.getPos()
                : event.getPos().relative(state.getValue(BedBlock.FACING));
        var sleepers = level.getEntitiesOfClass(PigVillager.class, new AABB(head).inflate(1),
                pig -> pig.isAlive() && pig.isSleeping() && pig.getSleepingPos().filter(head::equals).isPresent());
        if (sleepers.isEmpty()) return;
        if (!level.isClientSide) sleepers.get(0).stopSleeping();
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
    }
}
