package com.starfantasy.pigworld.pigbin.item;

import com.starfantasy.pigworld.pigbin.config.SyncedPigBinConfig;
import com.starfantasy.pigworld.pigbin.data.BinRelocation;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

public final class BigPigBinItem extends BlockItem {
    public BigPigBinItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(getDescriptionId(stack)).withStyle(ChatFormatting.LIGHT_PURPLE);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        return BinRelocation.place(context, () -> super.place(context));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starfantasy_pigworld.big_pig_bin.auto_sell").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.starfantasy_pigworld.big_pig_bin.chunk_loader").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.starfantasy_pigworld.big_pig_bin.place_limit", SyncedPigBinConfig.maxBinsPerPlayer()).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.starfantasy_pigworld.big_pig_bin.collect").withStyle(ChatFormatting.GRAY));
    }
}
