package com.starfantasy.pigworld.pigbin.event;

import com.starfantasy.pigworld.pigbin.PigBinModule;
import com.starfantasy.pigworld.pigbin.block.BigPigBinBlock;
import com.starfantasy.pigworld.pigbin.block.BigPigBinBlockEntity;
import com.starfantasy.pigworld.pigbin.command.PigBinCommands;
import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
import com.starfantasy.pigworld.pigbin.data.BinRecord;
import com.starfantasy.pigworld.pigbin.data.BinRelocation;
import com.starfantasy.pigworld.pigbin.data.PigBinData;
import com.starfantasy.pigworld.pigbin.network.PigBinNetwork;
import com.starfantasy.pigworld.pigbin.registry.PigBinRegistry;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class PigBinEvents {
    private static final int BINS_PER_TICK = 20;
    private static final Queue<BinRecord> recoveryQueue = new ArrayDeque<>();
    private static final Queue<BinRecord> previewQueue = new ArrayDeque<>();
    private static final Queue<BinRecord> settlementQueue = new ArrayDeque<>();
    private static final Set<UUID> recoveryNotifiedOwners = new LinkedHashSet<>();
    private static final Set<UUID> settlementOwners = new LinkedHashSet<>();
    private static final Map<UUID, Set<ResourceLocation>> settlementSoldItems = new LinkedHashMap<>();
    private static final Map<UUID, Map<ResourceLocation, Integer>> settlementInflationPercents = new LinkedHashMap<>();
    private static long queuedDay = Long.MIN_VALUE;

    private PigBinEvents() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        PigBinConfig.load();
        PigBinData.get(event.getServer()).restoreForceLoadedChunks(event.getServer());
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        PigBinCommands.register(event.getDispatcher(), event.getBuildContext());
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PigBinNetwork.syncConfigTo(player);
            PigBinSaleAdvancements.awardEarned(player, PigBinData.get(player.server));
        }
    }

    @SubscribeEvent
    public static void onAdvancementEarned(AdvancementEvent.AdvancementEarnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && event.getAdvancement().getId().equals(PigBinSaleAdvancements.START)) {
            PigBinSaleAdvancements.awardEarned(player, PigBinData.get(player.server));
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) BinRelocation.forget(player);
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        BinRelocation.finishPlacements(event.getServer());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        MinecraftServer server = event.getServer();
        BinRelocation.finishPlacements(server);
        ServerLevel overworld = server.overworld();
        long dayTime = overworld.getDayTime();
        long timeOfDay = Math.floorMod(dayTime, 24000L);
        long day = Math.floorDiv(dayTime, 24000L);

        if (recoveryQueue.isEmpty() && previewQueue.isEmpty() && settlementQueue.isEmpty() && day != queuedDay && isSettlementTime(timeOfDay)) {
            queuedDay = day;
            queueSettlement(PigBinData.get(server).allBins());
        }

        processSettlementQueue(server, day);
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START
                || !(event.getEntity() instanceof ServerPlayer player) || !player.isShiftKeyDown()) {
            return;
        }
        if (!event.getLevel().getBlockState(event.getPos()).is(PigBinRegistry.BIG_PIG_BIN.get())) {
            return;
        }

        if (BigPigBinBlock.collect(player.level(), event.getPos(), player)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    private static boolean isSettlementTime(long timeOfDay) {
        int start = PigBinConfig.settlementStartTime();
        int end = PigBinConfig.settlementEndTime();
        if (start <= end) {
            return timeOfDay >= start && timeOfDay <= end;
        }
        return timeOfDay >= start || timeOfDay <= end;
    }

    private static void queueSettlement(Collection<BinRecord> records) {
        recoveryQueue.clear();
        previewQueue.clear();
        settlementQueue.clear();
        recoveryNotifiedOwners.clear();
        settlementOwners.clear();
        settlementSoldItems.clear();
        settlementInflationPercents.clear();

        int limit = PigBinConfig.maxBinsPerPlayer();
        Map<UUID, Integer> counts = new LinkedHashMap<>();
        for (BinRecord record : records) {
            int count = counts.getOrDefault(record.ownerId(), 0);
            if (count < limit) {
                previewQueue.add(record);
                settlementQueue.add(record);
            } else {
                recoveryQueue.add(record);
            }
            counts.put(record.ownerId(), count + 1);
        }
    }

    private static void processSettlementQueue(MinecraftServer server, long day) {
        if (recoveryQueue.isEmpty() && previewQueue.isEmpty() && settlementQueue.isEmpty()) {
            return;
        }

        PigBinData data = PigBinData.get(server);
        if (!recoveryQueue.isEmpty()) {
            processRecoveryQueue(server, data);
            if (!recoveryQueue.isEmpty()) {
                return;
            }
        }

        if (!previewQueue.isEmpty()) {
            processPreviewQueue(server, data, day);
            if (!previewQueue.isEmpty()) {
                return;
            }
            prepareInflationPercents(data);
        }

        for (int i = 0; i < BINS_PER_TICK && !settlementQueue.isEmpty(); i++) {
            BinRecord record = settlementQueue.poll();
            ServerLevel level = PigBinData.level(server, record.dimension());
            if (level == null) {
                continue;
            }
            level.getChunk(record.pos());
            BlockEntity blockEntity = level.getBlockEntity(record.pos());
            if (!(blockEntity instanceof BigPigBinBlockEntity bin)) {
                data.unregisterBin(server, record.binId());
                PigBinModule.LOGGER.warn("[PigBin] Removed stale pig bin record while settling: {} {}", record.dimension(), record.pos());
                continue;
            }
            bin.settle(level, day, settlementInflationPercents.getOrDefault(record.ownerId(), Map.of()));
        }

        if (settlementQueue.isEmpty()) {
            recoveryNotifiedOwners.clear();
            settlementOwners.clear();
            settlementSoldItems.clear();
            settlementInflationPercents.clear();
        }
    }

    private static void processRecoveryQueue(MinecraftServer server, PigBinData data) {
        for (int i = 0; i < BINS_PER_TICK && !recoveryQueue.isEmpty(); i++) {
            BinRecord record = recoveryQueue.poll();
            ServerLevel level = PigBinData.level(server, record.dimension());
            if (level == null) {
                data.unregisterBin(server, record.binId());
                continue;
            }

            level.getChunk(record.pos());
            BlockEntity blockEntity = level.getBlockEntity(record.pos());
            if (!(blockEntity instanceof BigPigBinBlockEntity bin)) {
                data.unregisterBin(server, record.binId());
                continue;
            }

            bin.dropInventory(level);
            Block.popResource(level, record.pos(), new ItemStack(PigBinRegistry.BIG_PIG_BIN_ITEM.get()));
            data.unregisterBin(server, record.binId());
            level.removeBlock(record.pos(), false);

            ServerPlayer owner = server.getPlayerList().getPlayer(record.ownerId());
            if (owner != null && recoveryNotifiedOwners.add(record.ownerId())) {
                owner.sendSystemMessage(Component.translatable("message.starfantasy_pigworld.big_pig_bin.over_limit_recovered").withStyle(ChatFormatting.RED));
            }
        }
    }

    private static void processPreviewQueue(MinecraftServer server, PigBinData data, long day) {
        for (int i = 0; i < BINS_PER_TICK && !previewQueue.isEmpty(); i++) {
            BinRecord record = previewQueue.poll();
            settlementOwners.add(record.ownerId());
            ServerLevel level = PigBinData.level(server, record.dimension());
            if (level == null) {
                continue;
            }
            level.getChunk(record.pos());
            BlockEntity blockEntity = level.getBlockEntity(record.pos());
            if (!(blockEntity instanceof BigPigBinBlockEntity bin) || bin.lastSettlementDay() == day) {
                continue;
            }
            Set<ResourceLocation> itemIds = bin.previewSaleItemIds(data);
            if (!itemIds.isEmpty()) {
                settlementSoldItems.computeIfAbsent(record.ownerId(), ignored -> new LinkedHashSet<>()).addAll(itemIds);
            }
        }
    }

    private static void prepareInflationPercents(PigBinData data) {
        for (UUID ownerId : settlementOwners) {
            Set<ResourceLocation> soldItems = settlementSoldItems.getOrDefault(ownerId, Set.of());
            settlementInflationPercents.put(ownerId, data.updateInflationPercents(ownerId, soldItems));
        }
    }
}
