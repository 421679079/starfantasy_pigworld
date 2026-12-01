package com.starfantasy.pigworld;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
/** One submitted order per player's current overworld calendar day, across all dimensions. */
public final class ZhugeliangDays extends SavedData {
    private final Map<UUID,Long> days=new HashMap<>();
    public static ZhugeliangDays get(MinecraftServer server){return server.overworld().getDataStorage().computeIfAbsent(ZhugeliangDays::load,ZhugeliangDays::new,"pigworld_zhugeliang_days");}
    public static ZhugeliangDays getAlchemist(MinecraftServer server){return server.overworld().getDataStorage().computeIfAbsent(ZhugeliangDays::load,ZhugeliangDays::new,"pigworld_alchemist_days");}
    public boolean used(UUID player,long day){return Objects.equals(days.get(player),day);}
    public boolean consume(UUID player,long day){if(used(player,day))return false;days.put(player,day);setDirty();return true;}
    public static ZhugeliangDays load(CompoundTag tag){var data=new ZhugeliangDays();for(var value:tag.getList("Players",10)){var entry=(CompoundTag)value;if(entry.hasUUID("Player"))data.days.put(entry.getUUID("Player"),entry.getLong("Day"));}return data;}
    @Override public CompoundTag save(CompoundTag tag){var list=new ListTag();days.forEach((id,day)->{var t=new CompoundTag();t.putUUID("Player",id);t.putLong("Day",day);list.add(t);});tag.put("Players",list);return tag;}
}
