package com.starfantasy.pigworld;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid=PigWorldMod.ID)
public final class AdvancementMusicEvents {
    @SubscribeEvent public static void earned(AdvancementEvent.AdvancementEarnEvent event){
        if(!(event.getEntity() instanceof ServerPlayer player))return;
        if (event.getAdvancement().getId().equals(PigWorldMod.id("enter_pigworld"))) {
            BigPigNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new BigPigNetwork.EntryMusic());
        }
    }
    private AdvancementMusicEvents(){}
}
