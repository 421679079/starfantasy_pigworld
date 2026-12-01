package com.starfantasy.pigworld.pigbin.data;

import com.starfantasy.pigworld.pigbin.PigBinModule;
import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
import com.starfantasy.pigworld.pigbin.registry.PigBinRegistry;
import com.starfantasy.pigworld.pigbin.shop.ShopEntry;
import com.starfantasy.pigworld.pigbin.shop.ShopTab;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.common.world.ForgeChunkManager;

public final class PigBinData extends SavedData {
    public static final long SALE_MILESTONE_CAP = 100_000_000L;
    private static final String DATA_NAME = PigBinModule.MOD_ID + "_pig_bin";
    private final Map<UUID, Long> balances = new LinkedHashMap<>();
    private final Map<UUID, Map<String, List<ShopEntry>>> shopExtras = new LinkedHashMap<>();
    // Session-only versions invalidate purchase requests from an older catalog.
    private final Map<UUID, Long> shopRevisions = new LinkedHashMap<>();
    private final Map<UUID, Long> totalEarned = new LinkedHashMap<>();
    private final Map<UUID, Long> saleMilestoneEarnings = new LinkedHashMap<>();
    private final Map<UUID, ReceiptHistory> receiptHistories = new LinkedHashMap<>();
    // The existing NBT field counts bonus slots.
    private final Map<UUID, Integer> extraSellSlots = new LinkedHashMap<>();
    private final Map<UUID, long[]> gachaCounts = new LinkedHashMap<>();
    private final Map<UUID, int[]> gachaPity = new LinkedHashMap<>();
    private final Map<UUID, Map<Integer, Set<ResourceLocation>>> gachaExtraRewards = new LinkedHashMap<>();
    private final Map<UUID, ResourceLocation> gachaTargetItems = new LinkedHashMap<>();
    private final Map<UUID, Integer> gachaTargetCounters = new LinkedHashMap<>();
    private final Map<UUID, Map<ResourceLocation, Integer>> inflationPercents = new LinkedHashMap<>();
    private final Map<UUID, BinRecord> bins = new LinkedHashMap<>();

    public static PigBinData get(MinecraftServer server) {
        ServerLevel level = server.overworld();
        return level.getDataStorage().computeIfAbsent(PigBinData::load, PigBinData::new, DATA_NAME);
    }

    public static PigBinData load(CompoundTag tag) {
        PigBinData data = new PigBinData();
        ListTag accountList = tag.getList("Accounts", 10);
        for (int i = 0; i < accountList.size(); i++) {
            CompoundTag accountTag = accountList.getCompound(i);
            UUID playerId = accountTag.getUUID("Player");
            Map<String, List<ShopEntry>> extras = new LinkedHashMap<>();
            ListTag savedExtras = accountTag.getList("ShopExtras", 10);
            for (int j = 0; j < savedExtras.size(); j++) {
                CompoundTag saved = savedExtras.getCompound(j);
                try {
                    extras.computeIfAbsent(saved.getString("Tab"), ignored -> new ArrayList<>()).add(ShopEntry.load(saved));
                } catch (IllegalArgumentException error) {
                    PigBinModule.LOGGER.warn("[PigBin] Ignoring invalid saved shop extra for {}", playerId, error);
                }
            }
            if (!extras.isEmpty()) data.shopExtras.put(playerId, extras);
            data.balances.put(playerId, accountTag.getLong("Balance"));
            data.totalEarned.put(playerId, accountTag.getLong("TotalEarned"));
            if (accountTag.contains("SaleMilestoneEarnings")) {
                long earned = accountTag.getLong("SaleMilestoneEarnings");
                data.saleMilestoneEarnings.put(playerId, Math.max(0L, Math.min(SALE_MILESTONE_CAP, earned)));
            }
            if (accountTag.contains("ReceiptHistory")) {
                data.receiptHistories.put(playerId, ReceiptHistory.load(accountTag.getCompound("ReceiptHistory")));
            }
            data.extraSellSlots.put(playerId, Math.max(0, accountTag.getInt("UnlockedSellSlots")));
            data.gachaCounts.put(playerId, longArray(accountTag.getLongArray("GachaCounts")));
            data.gachaPity.put(playerId, intArray(accountTag.getIntArray("GachaPity")));
            data.gachaExtraRewards.put(playerId, loadGachaExtraRewards(accountTag.getList("GachaExtraRewards", 10)));
            if (accountTag.contains("GachaTargetItem")) {
                ResourceLocation targetItem = ResourceLocation.tryParse(accountTag.getString("GachaTargetItem"));
                if (targetItem != null) {
                    data.gachaTargetItems.put(playerId, targetItem);
                    data.gachaTargetCounters.put(playerId, Math.max(0, accountTag.getInt("GachaTargetCounter")));
                }
            }
            data.inflationPercents.put(playerId, loadInflationPercents(accountTag.getList("InflationPercents", 10)));
        }

        ListTag binList = tag.getList("Bins", 10);
        for (int i = 0; i < binList.size(); i++) {
            CompoundTag binTag = binList.getCompound(i);
            UUID binId = binTag.getUUID("Bin");
            UUID ownerId = binTag.getUUID("Owner");
            ResourceLocation dimension = ResourceLocation.tryParse(binTag.getString("Dimension"));
            if (dimension == null) {
                continue;
            }
            BlockPos pos = new BlockPos(binTag.getInt("X"), binTag.getInt("Y"), binTag.getInt("Z"));
            BinRecord record = new BinRecord(binId, ownerId, binTag.getString("OwnerName"), dimension, pos);
            data.bins.put(binId, record);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag accountList = new ListTag();
        Map<UUID, Boolean> accountIds = new LinkedHashMap<>();
        for (UUID playerId : shopExtras.keySet()) accountIds.put(playerId, true);
        for (UUID playerId : balances.keySet()) {
            accountIds.put(playerId, true);
        }
        for (UUID playerId : totalEarned.keySet()) {
            accountIds.put(playerId, true);
        }
        for (UUID playerId : saleMilestoneEarnings.keySet()) {
            accountIds.put(playerId, true);
        }
        for (UUID playerId : receiptHistories.keySet()) {
            accountIds.put(playerId, true);
        }
        for (UUID playerId : extraSellSlots.keySet()) {
            accountIds.put(playerId, true);
        }
        for (UUID playerId : gachaCounts.keySet()) {
            accountIds.put(playerId, true);
        }
        for (UUID playerId : gachaPity.keySet()) {
            accountIds.put(playerId, true);
        }
        for (UUID playerId : gachaExtraRewards.keySet()) {
            accountIds.put(playerId, true);
        }
        for (UUID playerId : gachaTargetItems.keySet()) {
            accountIds.put(playerId, true);
        }
        for (UUID playerId : inflationPercents.keySet()) {
            accountIds.put(playerId, true);
        }
        for (UUID playerId : accountIds.keySet()) {
            CompoundTag accountTag = new CompoundTag();
            accountTag.putUUID("Player", playerId);
            ListTag extras = new ListTag();
            shopExtras.getOrDefault(playerId, Map.of()).forEach((tabId, entries) -> entries.forEach(entry -> {
                CompoundTag saved = entry.save();
                saved.putString("Tab", tabId);
                extras.add(saved);
            }));
            accountTag.put("ShopExtras", extras);
            accountTag.putLong("Balance", balances.getOrDefault(playerId, 0L));
            accountTag.putLong("TotalEarned", totalEarned.getOrDefault(playerId, 0L));
            Long saleEarnings = saleMilestoneEarnings.get(playerId);
            if (saleEarnings != null) {
                accountTag.putLong("SaleMilestoneEarnings", saleEarnings);
            }
            ReceiptHistory receiptHistory = receiptHistories.getOrDefault(playerId, ReceiptHistory.EMPTY);
            if (!receiptHistory.isEmpty()) {
                accountTag.put("ReceiptHistory", receiptHistory.save());
            }
            accountTag.putInt("UnlockedSellSlots", extraSellSlots(playerId));
            accountTag.putLongArray("GachaCounts", gachaCounts(playerId));
            accountTag.putIntArray("GachaPity", gachaPity(playerId));
            accountTag.put("GachaExtraRewards", saveGachaExtraRewards(gachaExtraRewards.getOrDefault(playerId, Map.of())));
            ResourceLocation targetItem = gachaTargetItems.get(playerId);
            if (targetItem != null) {
                accountTag.putString("GachaTargetItem", targetItem.toString());
                accountTag.putInt("GachaTargetCounter", Math.max(0, gachaTargetCounters.getOrDefault(playerId, 0)));
            }
            accountTag.put("InflationPercents", saveInflationPercents(inflationPercents.getOrDefault(playerId, Map.of())));
            accountList.add(accountTag);
        }
        tag.put("Accounts", accountList);

        ListTag binList = new ListTag();
        for (BinRecord record : bins.values()) {
            CompoundTag binTag = new CompoundTag();
            binTag.putUUID("Bin", record.binId());
            binTag.putUUID("Owner", record.ownerId());
            binTag.putString("OwnerName", record.ownerName());
            binTag.putString("Dimension", record.dimension().toString());
            binTag.putInt("X", record.pos().getX());
            binTag.putInt("Y", record.pos().getY());
            binTag.putInt("Z", record.pos().getZ());
            binList.add(binTag);
        }
        tag.put("Bins", binList);
        return tag;
    }

    public long balance(UUID playerId) {
        return balances.getOrDefault(playerId, 0L);
    }

    public List<ShopTab> shopTabs(UUID playerId) {
        Map<String, List<ShopEntry>> extras = shopExtras.getOrDefault(playerId, Map.of());
        List<ShopTab> result = new ArrayList<>();
        for (ShopTab tab : PigBinConfig.shopTabs()) {
            List<ShopEntry> entries = new ArrayList<>(tab.entries());
            entries.addAll(extras.getOrDefault(tab.id(), List.of()));
            result.add(new ShopTab(tab.id(), tab.name(), entries));
        }
        return List.copyOf(result);
    }

    public boolean addShopExtra(UUID playerId, String tabId, ShopEntry entry) {
        if (PigBinConfig.shopTabs().stream().noneMatch(tab -> tab.id().equals(tabId))) {
            throw new IllegalArgumentException("Unknown shop tab: " + tabId);
        }
        List<ShopEntry> entries = shopExtras.computeIfAbsent(playerId, ignored -> new LinkedHashMap<>())
                .computeIfAbsent(tabId, ignored -> new ArrayList<>());
        if (entries.stream().anyMatch(existing -> existing.save().equals(entry.save()))) return false;
        entries.add(entry);
        setDirty();
        return true;
    }

    public int clearShopExtras(UUID playerId) {
        Map<String, List<ShopEntry>> removed = shopExtras.remove(playerId);
        if (removed == null) return 0;
        setDirty();
        return removed.values().stream().mapToInt(List::size).sum();
    }

    public long nextShopRevision(UUID playerId) {
        long next = shopRevision(playerId) + 1L;
        shopRevisions.put(playerId, next);
        return next;
    }

    public long shopRevision(UUID playerId) {
        return shopRevisions.getOrDefault(playerId, 0L);
    }

    public long totalEarned(UUID playerId) {
        return totalEarned.getOrDefault(playerId, 0L);
    }

    public boolean hasCompletedSale(UUID playerId) {
        return saleMilestoneEarnings.containsKey(playerId);
    }

    public long saleMilestoneEarnings(UUID playerId) {
        return saleMilestoneEarnings.getOrDefault(playerId, 0L);
    }

    public void recordCompletedSale(UUID playerId, long acceptedProfit) {
        long current = saleMilestoneEarnings(playerId);
        long accepted = Math.min(Math.max(0L, acceptedProfit), SALE_MILESTONE_CAP - current);
        if (accepted > 0L || !hasCompletedSale(playerId)) {
            saleMilestoneEarnings.put(playerId, current + accepted);
            setDirty();
        }
    }

    public ReceiptHistory receiptHistory(UUID playerId) {
        return receiptHistories.getOrDefault(playerId, ReceiptHistory.EMPTY);
    }

    public void recordReceipt(UUID playerId, long day, long profitUnits, long inflationLossUnits) {
        if (profitUnits <= 0L && inflationLossUnits <= 0L) {
            return;
        }
        receiptHistories.put(playerId, receiptHistory(playerId).withSettlement(day, Math.max(0L, profitUnits), Math.max(0L, inflationLossUnits)));
        setDirty();
    }

    public int unlockedSellSlots(UUID playerId) {
        return (int) Math.min(27L, (long) PigBinConfig.initialSellSlots() + extraSellSlots(playerId));
    }

    public int extraSellSlots(UUID playerId) {
        return Math.max(0, extraSellSlots.getOrDefault(playerId, 0));
    }

    public boolean upgradeSellSlots(UUID playerId) {
        int current = unlockedSellSlots(playerId);
        if (current >= 27) {
            return false;
        }
        extraSellSlots.put(playerId, extraSellSlots(playerId) + 1);
        setDirty();
        return true;
    }

    public long gachaCount(UUID playerId, int rarity) {
        if (rarity < 1 || rarity > 4) {
            return 0L;
        }
        return gachaCounts(playerId)[rarity];
    }

    public int gachaPityCounter(UUID playerId, int rarity) {
        if (rarity < 1 || rarity > 4) {
            return 0;
        }
        return gachaPity(playerId)[rarity];
    }

    public Set<ResourceLocation> gachaExtraRewards(UUID playerId, int rarity) {
        if (rarity < 1 || rarity > 4) {
            return Set.of();
        }
        return Collections.unmodifiableSet(gachaExtraRewards(playerId).get(rarity));
    }

    public boolean addGachaExtraReward(UUID playerId, int rarity, ResourceLocation itemId) {
        if (rarity < 1 || rarity > 4) {
            return false;
        }
        boolean changed = gachaExtraRewards(playerId).get(rarity).add(itemId);
        if (changed) {
            setDirty();
        }
        return changed;
    }

    public boolean removeGachaExtraReward(UUID playerId, int rarity, ResourceLocation itemId) {
        if (rarity < 1 || rarity > 4) {
            return false;
        }
        boolean changed = gachaExtraRewards(playerId).get(rarity).remove(itemId);
        if (changed) {
            setDirty();
        }
        return changed;
    }

    public int clearGachaExtraRewards(UUID playerId, int rarity) {
        if (rarity < 1 || rarity > 4) {
            return 0;
        }
        Set<ResourceLocation> rewards = gachaExtraRewards(playerId).get(rarity);
        int removed = rewards.size();
        if (removed > 0) {
            rewards.clear();
            setDirty();
        }
        return removed;
    }

    public ResourceLocation gachaTargetItem(UUID playerId) {
        return gachaTargetItems.get(playerId);
    }

    public int gachaTargetCounter(UUID playerId) {
        if (!gachaTargetItems.containsKey(playerId)) {
            return 0;
        }
        return Math.max(0, gachaTargetCounters.getOrDefault(playerId, 0));
    }

    public void setGachaTarget(UUID playerId, ResourceLocation itemId) {
        if (itemId == null) {
            clearGachaTarget(playerId);
            return;
        }
        gachaTargetItems.put(playerId, itemId);
        gachaTargetCounters.put(playerId, 0);
        setDirty();
    }

    public void clearGachaTarget(UUID playerId) {
        boolean changed = gachaTargetItems.remove(playerId) != null;
        changed |= gachaTargetCounters.remove(playerId) != null;
        if (changed) {
            setDirty();
        }
    }

    public void recordLegendaryTargetResult(UUID playerId, ResourceLocation itemId) {
        ResourceLocation targetItem = gachaTargetItems.get(playerId);
        if (targetItem == null) {
            return;
        }
        if (targetItem.equals(itemId)) {
            gachaTargetCounters.put(playerId, 0);
        } else {
            gachaTargetCounters.put(playerId, Math.max(0, gachaTargetCounters.getOrDefault(playerId, 0)) + 1);
        }
        setDirty();
    }

    public Map<ResourceLocation, Integer> inflationPercents(UUID playerId) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(inflationPercents.getOrDefault(playerId, Map.of())));
    }

    public Map<ResourceLocation, Integer> updateInflationPercents(UUID playerId, Set<ResourceLocation> soldItemIds) {
        Map<ResourceLocation, Integer> current = inflationPercents.computeIfAbsent(playerId, ignored -> new LinkedHashMap<>());
        boolean changed = false;
        if (!PigBinConfig.inflationActive() || soldItemIds.isEmpty()) {
            if (!current.isEmpty()) {
                current.clear();
                setDirty();
            }
            return PigBinConfig.inflationActive() ? Map.of() : fullPricePercents(soldItemIds);
        }

        Set<ResourceLocation> sold = new LinkedHashSet<>(soldItemIds);
        List<ResourceLocation> stale = new ArrayList<>();
        for (ResourceLocation itemId : current.keySet()) {
            if (!sold.contains(itemId)) {
                stale.add(itemId);
            }
        }
        for (ResourceLocation itemId : stale) {
            current.remove(itemId);
            changed = true;
        }

        Map<ResourceLocation, Integer> result = new LinkedHashMap<>();
        int decrease = PigBinConfig.inflationDecreasePercentPerRepeat();
        int minimum = PigBinConfig.inflationMinimumPricePercent();
        for (ResourceLocation itemId : sold) {
            Integer previous = current.get(itemId);
            int percent = previous == null ? 100 : Math.max(0, Math.min(100, previous));
            int nextPercent = Math.max(minimum, percent - decrease);
            nextPercent = Math.max(0, Math.min(100, nextPercent));
            if (previous == null || previous != nextPercent) {
                current.put(itemId, nextPercent);
                changed = true;
            }
            result.put(itemId, percent);
        }

        if (changed) {
            setDirty();
        }
        return Collections.unmodifiableMap(result);
    }

    public void recordGachaResult(UUID playerId, int rarity) {
        int clampedRarity = Math.max(1, Math.min(4, rarity));
        long[] counts = gachaCounts(playerId);
        int[] pity = gachaPity(playerId);
        counts[clampedRarity]++;
        for (int tier = 1; tier <= 4; tier++) {
            if (PigBinConfig.gachaPity(tier) <= 0) {
                pity[tier] = 0;
            } else if (clampedRarity >= tier) {
                pity[tier] = 0;
            } else {
                pity[tier]++;
            }
        }
        setDirty();
    }

    public void addBalance(UUID playerId, long units, boolean countsAsEarned) {
        if (units <= 0L) {
            return;
        }
        long before = balance(playerId);
        long after = Math.min(PigBinModule.MAX_MONEY, before + units);
        long accepted = after - before;
        balances.put(playerId, after);
        if (countsAsEarned) {
            totalEarned.put(playerId, Math.min(PigBinModule.MAX_MONEY, totalEarned(playerId) + accepted));
        }
        setDirty();
    }

    public boolean withdraw(UUID playerId, long units) {
        if (units <= 0L || balance(playerId) < units) {
            return false;
        }
        balances.put(playerId, balance(playerId) - units);
        setDirty();
        return true;
    }

    public int countBins(UUID ownerId) {
        int count = 0;
        for (BinRecord record : bins.values()) {
            if (record.ownerId().equals(ownerId)) {
                count++;
            }
        }
        return count;
    }

    public boolean canPlaceBin(UUID ownerId) {
        return countBins(ownerId) < PigBinConfig.maxBinsPerPlayer();
    }

    public List<BinRecord> binsFor(UUID ownerId) {
        List<BinRecord> result = new ArrayList<>();
        for (BinRecord record : bins.values()) {
            if (record.ownerId().equals(ownerId)) {
                result.add(record);
            }
        }
        return result;
    }

    public Collection<BinRecord> allBins() {
        return List.copyOf(bins.values());
    }

    public BinRecord findAt(ResourceLocation dimension, BlockPos pos) {
        for (BinRecord record : bins.values()) {
            if (record.dimension().equals(dimension) && record.pos().equals(pos)) {
                return record;
            }
        }
        return null;
    }

    public void registerBin(MinecraftServer server, BinRecord record) {
        bins.put(record.binId(), record);
        forceChunk(server, record, true);
        setDirty();
    }

    public void unregisterBin(MinecraftServer server, UUID binId) {
        BinRecord record = bins.remove(binId);
        if (record != null) {
            if (!hasBinInSameChunk(record)) {
                forceChunk(server, record, false);
            }
            setDirty();
        }
    }

    private boolean hasBinInSameChunk(BinRecord removed) {
        for (BinRecord record : bins.values()) {
            if (record.sameChunk(removed)) {
                return true;
            }
        }
        return false;
    }

    public void restoreForceLoadedChunks(MinecraftServer server) {
        List<UUID> stale = new ArrayList<>();
        for (BinRecord record : bins.values()) {
            ServerLevel level = level(server, record.dimension());
            if (level == null) {
                PigBinModule.LOGGER.warn("[PigBin] Missing dimension for pig bin record: {}", record.dimension());
                continue;
            }

            forceChunk(server, record, true);
            level.getChunk(record.pos());
            if (!level.getBlockState(record.pos()).is(PigBinRegistry.BIG_PIG_BIN.get())) {
                stale.add(record.binId());
                forceChunk(server, record, false);
                PigBinModule.LOGGER.warn("[PigBin] Removed stale pig bin record at {} {}", record.dimension(), record.pos());
            } else {
                PigBinModule.LOGGER.info("[PigBin] Restored force-loaded pig bin chunk at {} {}", record.dimension(), record.pos());
            }
        }

        if (!stale.isEmpty()) {
            for (UUID binId : stale) {
                bins.remove(binId);
            }
            setDirty();
        }
    }

    public static ResourceLocation dimensionId(Level level) {
        return level.dimension().location();
    }

    public static ServerLevel level(MinecraftServer server, ResourceLocation dimension) {
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, dimension);
        return server.getLevel(key);
    }

    private static void forceChunk(MinecraftServer server, BinRecord record, boolean add) {
        ServerLevel level = level(server, record.dimension());
        if (level == null) {
            return;
        }
        ForgeChunkManager.forceChunk(level, PigBinModule.MOD_ID, record.pos(), record.chunkX(), record.chunkZ(), add, true);
    }

    private long[] gachaCounts(UUID playerId) {
        return gachaCounts.computeIfAbsent(playerId, ignored -> new long[5]);
    }

    private int[] gachaPity(UUID playerId) {
        return gachaPity.computeIfAbsent(playerId, ignored -> new int[5]);
    }

    private Map<Integer, Set<ResourceLocation>> gachaExtraRewards(UUID playerId) {
        return gachaExtraRewards.computeIfAbsent(playerId, ignored -> emptyGachaExtraRewards());
    }

    private static Map<Integer, Set<ResourceLocation>> emptyGachaExtraRewards() {
        Map<Integer, Set<ResourceLocation>> result = new LinkedHashMap<>();
        for (int rarity = 1; rarity <= 4; rarity++) {
            result.put(rarity, new LinkedHashSet<>());
        }
        return result;
    }

    private static ListTag saveGachaExtraRewards(Map<Integer, Set<ResourceLocation>> rewards) {
        ListTag list = new ListTag();
        for (int rarity = 1; rarity <= 4; rarity++) {
            Set<ResourceLocation> items = rewards.getOrDefault(rarity, Set.of());
            if (items.isEmpty()) {
                continue;
            }
            CompoundTag rarityTag = new CompoundTag();
            rarityTag.putInt("Rarity", rarity);
            ListTag itemList = new ListTag();
            for (ResourceLocation itemId : items) {
                CompoundTag itemTag = new CompoundTag();
                itemTag.putString("Item", itemId.toString());
                itemList.add(itemTag);
            }
            rarityTag.put("Items", itemList);
            list.add(rarityTag);
        }
        return list;
    }

    private static Map<Integer, Set<ResourceLocation>> loadGachaExtraRewards(ListTag list) {
        Map<Integer, Set<ResourceLocation>> result = emptyGachaExtraRewards();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag rarityTag = list.getCompound(i);
            int rarity = rarityTag.getInt("Rarity");
            if (rarity < 1 || rarity > 4) {
                continue;
            }
            ListTag itemList = rarityTag.getList("Items", 10);
            Set<ResourceLocation> items = result.get(rarity);
            for (int j = 0; j < itemList.size(); j++) {
                ResourceLocation itemId = ResourceLocation.tryParse(itemList.getCompound(j).getString("Item"));
                if (itemId != null) {
                    items.add(itemId);
                }
            }
        }
        return result;
    }

    private static Map<ResourceLocation, Integer> fullPricePercents(Set<ResourceLocation> soldItemIds) {
        Map<ResourceLocation, Integer> result = new LinkedHashMap<>();
        for (ResourceLocation itemId : soldItemIds) {
            result.put(itemId, 100);
        }
        return Collections.unmodifiableMap(result);
    }

    private static ListTag saveInflationPercents(Map<ResourceLocation, Integer> percents) {
        ListTag list = new ListTag();
        for (Map.Entry<ResourceLocation, Integer> entry : percents.entrySet()) {
            CompoundTag itemTag = new CompoundTag();
            itemTag.putString("Item", entry.getKey().toString());
            itemTag.putInt("Percent", Math.max(0, Math.min(100, entry.getValue())));
            list.add(itemTag);
        }
        return list;
    }

    private static Map<ResourceLocation, Integer> loadInflationPercents(ListTag list) {
        Map<ResourceLocation, Integer> result = new LinkedHashMap<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag itemTag = list.getCompound(i);
            ResourceLocation itemId = ResourceLocation.tryParse(itemTag.getString("Item"));
            if (itemId == null) {
                continue;
            }
            result.put(itemId, Math.max(0, Math.min(100, itemTag.getInt("Percent"))));
        }
        return result;
    }

    private static long[] longArray(long[] saved) {
        long[] result = new long[5];
        if (saved != null) {
            System.arraycopy(saved, 0, result, 0, Math.min(saved.length, result.length));
        }
        return result;
    }

    private static int[] intArray(int[] saved) {
        int[] result = new int[5];
        if (saved != null) {
            System.arraycopy(saved, 0, result, 0, Math.min(saved.length, result.length));
        }
        return result;
    }
}
