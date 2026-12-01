package com.starfantasy.pigworld.pigbin.item;

import com.starfantasy.pigworld.pigbin.block.BigPigBinBlockEntity;
import com.starfantasy.pigworld.pigbin.data.PigBinData;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class PigBinUpgradeCardItem extends Item {
    public PigBinUpgradeCardItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(getDescriptionId(stack)).withStyle(ChatFormatting.YELLOW);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starfantasy_pigworld.pig_bin_upgrade_card.use").withStyle(ChatFormatting.AQUA));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.pass(stack);
        }
        return new InteractionResultHolder<>(upgrade(serverPlayer, stack), stack);
    }

    private static InteractionResult upgrade(ServerPlayer player, ItemStack stack) {
        PigBinData data = PigBinData.get(player.server);
        if (!data.upgradeSellSlots(player.getUUID())) {
            player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.sell_slots_full"), true);
            return InteractionResult.CONSUME;
        }

        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        int unlocked = data.unlockedSellSlots(player.getUUID());
        player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.sell_slot_unlocked", unlocked, BigPigBinBlockEntity.SLOT_COUNT), true);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.2F);
        return InteractionResult.CONSUME;
    }
}
