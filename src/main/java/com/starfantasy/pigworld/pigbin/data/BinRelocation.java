package com.starfantasy.pigworld.pigbin.data;

import com.starfantasy.pigworld.pigbin.block.BigPigBinBlock;
import com.starfantasy.pigworld.pigbin.block.BigPigBinBlockEntity;
import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;

/** Server-only two-click confirmation; commits after Forge's placement cancellation/rollback. */
public final class BinRelocation {
    private static final Map<ServerPlayer, Long> REJECTED_AT = new WeakHashMap<>();
    private static final Map<ServerPlayer, BlockPos> PREPARING = new WeakHashMap<>();
    private static final Map<ServerPlayer, Pending> PENDING = new LinkedHashMap<>();

    private record Pending(ServerLevel level, BlockPos pos, UUID binId, List<BinRecord> oldBins,
                           ItemStack refund) { }

    private BinRelocation() { }

    public static boolean isPreparing(ServerPlayer player, BlockPos pos) {
        return pos.equals(PREPARING.get(player));
    }

    public static InteractionResult place(BlockPlaceContext context, Supplier<InteractionResult> vanillaPlace) {
        if (context.getLevel().isClientSide || !(context.getPlayer() instanceof ServerPlayer player)) {
            return vanillaPlace.get();
        }
        if (PENDING.containsKey(player)) return InteractionResult.FAIL;
        PigBinData data = PigBinData.get(player.server);
        if (data.canPlaceBin(player.getUUID())) {
            REJECTED_AT.remove(player);
            return vanillaPlace.get();
        }

        long now = player.server.overworld().getGameTime();
        Long first = REJECTED_AT.get(player);
        // The second hand / duplicate use packet in the same tick is not another click.
        if (first == null || now <= first || now - first > 20) {
            if (first == null || now != first) REJECTED_AT.put(player, now);
            List<BinRecord> records = data.binsFor(player.getUUID());
            String location = records.isEmpty() ? "" : location(records.get(0));
            player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.place_limit",
                    location).withStyle(ChatFormatting.AQUA), true);
            return InteractionResult.FAIL;
        }
        REJECTED_AT.remove(player);

        List<BinRecord> oldBins = new ArrayList<>();
        for (BinRecord record : data.binsFor(player.getUUID())) {
            ServerLevel level = PigBinData.level(player.server, record.dimension());
            if (level == null) return failed(player);
            level.getChunk(record.pos());
            if (matches(level, record.pos(), record.binId(), player)) oldBins.add(record);
            else data.unregisterBin(player.server, record.binId());
        }
        if (data.canPlaceBin(player.getUUID())) return vanillaPlace.get();
        int toRemove = data.countBins(player.getUUID()) - PigBinConfig.maxBinsPerPlayer() + 1;
        oldBins = List.copyOf(oldBins.subList(0, toRemove));

        BlockPos pos = context.getClickedPos().immutable();
        ServerLevel level = (ServerLevel) context.getLevel();
        ItemStack refund = player.getAbilities().instabuild ? ItemStack.EMPTY : context.getItemInHand().copyWithCount(1);
        PREPARING.put(player, pos);
        try {
            InteractionResult result = vanillaPlace.get();
            if (result.consumesAction() && level.getBlockEntity(pos) instanceof BigPigBinBlockEntity bin && bin.isOwner(player)) {
                PENDING.put(player, new Pending(level, pos, bin.binId(), oldBins, refund));
            }
            return result;
        } finally {
            PREPARING.remove(player);
        }
    }

    public static void finishPlacements(MinecraftServer server) {
        for (var entry : List.copyOf(PENDING.entrySet())) {
            ServerPlayer player = entry.getKey();
            if (player.server != server) continue;
            Pending pending = entry.getValue();
            PENDING.remove(player);
            // Forge restores the target snapshot and held stack when EntityPlaceEvent is cancelled.
            if (!matches(pending.level(), pending.pos(), pending.binId(), player)) continue;
            PigBinData data = PigBinData.get(server);
            boolean valid = pending.oldBins().stream().allMatch(record -> {
                ServerLevel oldLevel = PigBinData.level(server, record.dimension());
                return oldLevel != null && matches(oldLevel, record.pos(), record.binId(), player);
            });
            if (!valid) {
                // A changed bin invalidates the pending move.
                pending.level().removeBlock(pending.pos(), false);
                ItemStack refund = pending.refund().copy();
                if (!refund.isEmpty() && !player.getInventory().add(refund)) player.drop(refund, false);
                failed(player);
                continue;
            }
            for (BinRecord record : pending.oldBins()) {
                BigPigBinBlock.collect(PigBinData.level(server, record.dimension()), record.pos(), player);
            }
            data.registerBin(server, new BinRecord(pending.binId(), player.getUUID(), player.getGameProfile().getName(),
                    PigBinData.dimensionId(pending.level()), pending.pos()));
            player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.relocated",
                    location(pending.oldBins().get(0))).withStyle(ChatFormatting.YELLOW), true);
        }
    }

    private static String location(BinRecord record) {
        return record.dimension() + " " + record.pos().toShortString();
    }

    private static boolean matches(ServerLevel level, BlockPos pos, UUID id, ServerPlayer player) {
        return level.getBlockEntity(pos) instanceof BigPigBinBlockEntity bin && bin.binId().equals(id) && bin.isOwner(player);
    }

    private static InteractionResult failed(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.relocate_failed"), true);
        return InteractionResult.FAIL;
    }

    public static void forget(ServerPlayer player) { REJECTED_AT.remove(player); }
}
