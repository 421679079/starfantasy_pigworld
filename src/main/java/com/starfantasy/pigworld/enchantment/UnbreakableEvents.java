package com.starfantasy.pigworld.enchantment;

import com.starfantasy.pigworld.PigWorldMod;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = PigWorldMod.ID)
public final class UnbreakableEvents {
    private UnbreakableEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteract(PlayerInteractEvent event) {
        if (!event.getLevel().isClientSide()) {
            synchronizeEquipment(event.getEntity());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!event.getPlayer().level().isClientSide()) {
            synchronizeEquipment(event.getPlayer());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(AttackEntityEvent event) {
        if (!event.getEntity().level().isClientSide()) {
            synchronizeEquipment(event.getEntity());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingAttackEvent event) {
        if (!event.getEntity().level().isClientSide()) {
            // LivingAttack runs before shield and armor durability are consumed.
            synchronizeEquipment(event.getEntity());
        }
    }

    private static void synchronizeEquipment(LivingEntity entity) {
        for (var stack : entity.getAllSlots()) {
            UnbreakableState.synchronize(stack);
        }
    }
}
