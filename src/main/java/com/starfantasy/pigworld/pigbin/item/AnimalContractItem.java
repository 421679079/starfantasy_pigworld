package com.starfantasy.pigworld.pigbin.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class AnimalContractItem extends Item {
    public static final String ENTITY_ID_KEY = "EntityId";

    public AnimalContractItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(getDescriptionId(stack)).withStyle(ChatFormatting.YELLOW);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }

        EntityType<?> entityType = entityType(context.getItemInHand());
        if (entityType == null) {
            return InteractionResult.PASS;
        }

        BlockPos spawnPos = context.getClickedPos().relative(context.getClickedFace());
        Entity entity = entityType.spawn(serverLevel, context.getItemInHand(), context.getPlayer(), spawnPos, MobSpawnType.SPAWN_EGG, true, false);
        if (entity == null) {
            return InteractionResult.PASS;
        }

        Player player = context.getPlayer();
        if (player == null || !player.getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        MutableComponent line = Component.translatable("tooltip.starfantasy_pigworld.animal_contract.use").withStyle(ChatFormatting.AQUA);
        EntityType<?> entityType = entityType(stack);
        if (entityType == null) {
            line.append(Component.translatable("tooltip.starfantasy_pigworld.animal_contract.unknown").withStyle(ChatFormatting.GOLD));
        } else {
            line.append(Component.translatable(entityType.getDescriptionId()).withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(line);
    }

    private static EntityType<?> entityType(ItemStack stack) {
        if (!stack.hasTag()) {
            return null;
        }
        String id = stack.getTag().getString(ENTITY_ID_KEY);
        if (id.isBlank()) {
            return null;
        }
        return EntityType.byString(id).orElse(null);
    }
}
