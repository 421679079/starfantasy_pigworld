package com.starfantasy.pigworld.enchantment;

import com.starfantasy.pigworld.PigWorldMod;
import com.starfantasy.pigworld.enchantment.EnchantmentConfig.Values;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.server.ServerLifecycleHooks;

@Mod.EventBusSubscriber(modid = PigWorldMod.ID)
public final class EnchantmentConfigSync {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            PigWorldMod.id("enchantment_config"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    public static void register() {
        CHANNEL.registerMessage(0, Values.class, EnchantmentConfigSync::encode, EnchantmentConfigSync::decode, (values, context) -> {
            var packet = context.get();
            packet.enqueueWork(() -> EnchantmentConfig.acceptServerValues(values));
            packet.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void encode(Values values, FriendlyByteBuf buffer) {
        buffer.writeEnum(values.rarity());
        buffer.writeBoolean(values.allowTable());
        buffer.writeBoolean(values.allowLoot());
        buffer.writeBoolean(values.allowTrading());
    }

    public static Values decode(FriendlyByteBuf buffer) {
        return new Values(buffer.readEnum(Enchantment.Rarity.class), buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), EnchantmentConfig.localValues());
        }
    }

    public static void onConfigReload(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() != EnchantmentConfig.SPEC) return;
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            server.execute(() -> CHANNEL.send(PacketDistributor.ALL.noArg(), EnchantmentConfig.localValues()));
        }
    }

    private EnchantmentConfigSync() {}
}
