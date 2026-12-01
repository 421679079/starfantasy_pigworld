package com.starfantasy.pigworld.pigbin.item;

import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
import com.starfantasy.pigworld.pigbin.config.SyncedPigBinConfig;
import com.starfantasy.pigworld.pigbin.data.PigBinData;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class MoneyItem extends Item {
    public MoneyItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(getDescriptionId(stack)).withStyle(ChatFormatting.AQUA);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(stack);
        }

        int count = stack.getCount();
        if (count <= 0) {
            return InteractionResultHolder.success(stack);
        }

        long units = count * PigBinConfig.unitsPerCoin();
        PigBinData.get(serverPlayer.server).addBalance(serverPlayer.getUUID(), units, false);
        stack.shrink(count);
        serverPlayer.displayClientMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.deposited", PigBinConfig.formatMoney(units)), true);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starfantasy_pigworld.money.deposit").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.starfantasy_pigworld.money.exchange", SyncedPigBinConfig.unitsPerCoin()).withStyle(ChatFormatting.GOLD));
    }
}
