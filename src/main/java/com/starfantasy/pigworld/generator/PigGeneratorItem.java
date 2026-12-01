package com.starfantasy.pigworld.generator;

import com.starfantasy.pigworld.PigWorldContent;
import com.starfantasy.pigworld.PigWorldMod;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

@Mod.EventBusSubscriber(modid = PigWorldMod.ID)
public final class PigGeneratorItem extends BlockItem {
    static final String CAPTURED_ENTITY = "CapturedEntity";

    public PigGeneratorItem(Block block) {
        super(block, new Properties().stacksTo(1));
    }

    public static boolean isReleaseMode(Player player) {
        return player.isAlive() && !player.isSpectator() && player.isSecondaryUseActive()
                && player.getMainHandItem().is(PigWorldContent.PIG_GENERATOR_ITEM.get());
    }

    public static boolean hasCapturedEntity(ItemStack stack) {
        return storedEntity(stack) != null;
    }

    @SubscribeEvent
    public static void captureSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        capture(event, event.getTarget());
    }

    @SubscribeEvent
    public static void captureGeneral(PlayerInteractEvent.EntityInteract event) {
        capture(event, event.getTarget());
    }

    private static void capture(PlayerInteractEvent event, Entity target) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(PigWorldContent.PIG_GENERATOR_ITEM.get())) return;
        boolean serverSide = !event.getLevel().isClientSide;
        boolean captured = serverSide && capture(stack, target);
        if (!captured && !(target instanceof LivingEntity)) return;
        // On the client, interact-at has already been sent. Consume the click to avoid a duplicate general packet.
        InteractionResult result = InteractionResult.CONSUME;
        if (captured) {
            result = InteractionResult.SUCCESS;
        } else if (serverSide) {
            String key = storedEntity(stack) != null
                    ? "message.starfantasy_pigworld.pig_generator.capture_occupied"
                    : "message.starfantasy_pigworld.pig_generator.capture_unsupported";
            event.getEntity().displayClientMessage(Component.translatable(key), true);
            result = InteractionResult.FAIL;
        }
        event.setCancellationResult(result);
        event.setCanceled(true);
    }

    static boolean capture(ItemStack stack, Entity target) {
        if (!stack.is(PigWorldContent.PIG_GENERATOR_ITEM.get()) || stack.getCount() != 1 || storedEntity(stack) != null
                || target.level().isClientSide || !target.isAlive() || target instanceof Player
                || target.isPassenger() || target.isVehicle()
                || PigGeneratorConfig.get(BuiltInRegistries.ENTITY_TYPE.getKey(target.getType())) == null) {
            return false;
        }
        CompoundTag saved = new CompoundTag();
        if (!target.save(saved)) return false;
        stack.getOrCreateTagElement(BLOCK_ENTITY_TAG).put(CAPTURED_ENTITY, saved);
        // This runs in the player interaction packet, outside entity-section unload callbacks.
        target.discard();
        return true;
    }

    static void releaseAt(ServerPlayer player, BlockPos clicked, Direction face) {
        ItemStack stack = player.getMainHandItem();
        if (!isReleaseMode(player) || !hasCapturedEntity(stack)) return;
        ServerLevel level = player.serverLevel();
        BlockPos pos = clicked.relative(face);
        if (!player.canReach(clicked, 1.0) || !level.hasChunkAt(clicked) || level.isEmptyBlock(clicked)
                || !level.hasChunkAt(pos) || !level.mayInteract(player, pos) || !player.mayUseItemAt(pos, face, stack)
                || !release(stack, level, pos)) {
            player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.pig_generator.release_failed"), true);
        }
    }

    private static boolean release(ItemStack stack, ServerLevel level, BlockPos pos) {
        CompoundTag saved = storedEntity(stack);
        if (saved == null || !level.isInWorldBounds(pos)) return false;
        Entity entity = EntityType.create(saved, level).orElse(null);
        if (entity == null) return false;
        entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, entity.getYRot(), entity.getXRot());
        entity.setDeltaMovement(Vec3.ZERO);
        entity.fallDistance = 0;
        if (!level.addFreshEntity(entity)) return false;

        CompoundTag data = getBlockEntityData(stack);
        data.remove(CAPTURED_ENTITY);
        data.remove(PigGeneratorBlockEntity.PROGRESS);
        if (data.isEmpty()) stack.removeTagKey(BLOCK_ENTITY_TAG);
        return true;
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        ItemStack stack = context.getItemInHand();
        boolean creativeStoredData = !context.getLevel().isClientSide && context.getPlayer() != null
                && context.getPlayer().isCreative() && getBlockEntityData(stack) != null;
        InteractionResult result = super.place(context);
        if (creativeStoredData && result.consumesAction()) stack.removeTagKey(BLOCK_ENTITY_TAG);
        return result;
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        CompoundTag data = storedEntity(stack);
        return data == null ? Optional.empty() : Optional.of(new EntityPreview(data));
    }

    public record EntityPreview(CompoundTag data) implements TooltipComponent {}

    private static @Nullable CompoundTag storedEntity(ItemStack stack) {
        CompoundTag data = getBlockEntityData(stack);
        if (data == null) return null;
        CompoundTag entity = data.getCompound(CAPTURED_ENTITY);
        return entity.isEmpty() ? null : entity;
    }
}
