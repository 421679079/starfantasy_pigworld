package com.starfantasy.pigworld.pigbin.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

public final class ReceiptHistory {
    public static final int MAX_ENTRIES = 10;
    public static final ReceiptHistory EMPTY = new ReceiptHistory(List.of());

    private final List<Entry> entries;

    public ReceiptHistory(List<Entry> entries) {
        if (entries.size() > MAX_ENTRIES) {
            throw new IllegalArgumentException("Receipt history cannot contain more than " + MAX_ENTRIES + " entries");
        }
        this.entries = Collections.unmodifiableList(new ArrayList<>(entries));
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public List<Entry> entries() {
        return entries;
    }

    public ReceiptHistory withSettlement(long day, long profitUnits, long inflationLossUnits) {
        List<Entry> next = new ArrayList<>(entries);
        for (int i = 0; i < next.size(); i++) {
            Entry entry = next.get(i);
            if (entry.day() == day) {
                next.set(i, new Entry(day, safeAdd(entry.profitUnits(), profitUnits), safeAdd(entry.inflationLossUnits(), inflationLossUnits)));
                return new ReceiptHistory(next);
            }
        }
        if (next.size() == MAX_ENTRIES) {
            next.remove(0);
        }
        next.add(new Entry(day, profitUnits, inflationLossUnits));
        return new ReceiptHistory(next);
    }

    private static long safeAdd(long left, long right) {
        if (right > 0L && left > Long.MAX_VALUE - right) {
            return Long.MAX_VALUE;
        }
        return left + right;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (Entry entry : entries) {
            list.add(entry.save());
        }
        tag.put("Entries", list);
        return tag;
    }

    public static ReceiptHistory load(CompoundTag tag) {
        List<Entry> entries = new ArrayList<>();
        ListTag list = tag.getList("Entries", 10);
        for (int i = 0; i < list.size(); i++) {
            entries.add(Entry.load(list.getCompound(i)));
        }
        return new ReceiptHistory(entries);
    }

    public record Entry(long day, long profitUnits, long inflationLossUnits) {
        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putLong("Day", day);
            tag.putLong("ProfitUnits", profitUnits);
            tag.putLong("InflationLossUnits", inflationLossUnits);
            return tag;
        }

        public static Entry load(CompoundTag tag) {
            return new Entry(tag.getLong("Day"), tag.getLong("ProfitUnits"), tag.getLong("InflationLossUnits"));
        }
    }
}
