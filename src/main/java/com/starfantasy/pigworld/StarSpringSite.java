package com.starfantasy.pigworld;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Stores placement and protection bounds for the dimension's return spring. */
@Mod.EventBusSubscriber(modid=PigWorldMod.ID)
public final class StarSpringSite {
    public static final int MIN_X=-12, MAX_X=14, MIN_Z=-11, MAX_Z=14;
    public static final class SiteData extends SavedData {
        public boolean placed;
        public int baseY, bottom;
        public static SiteData load(CompoundTag tag) {
            var data=new SiteData();data.placed=tag.getBoolean("Placed");data.baseY=tag.getInt("BaseY");data.bottom=tag.getInt("Bottom");return data;
        }
        @Override public CompoundTag save(CompoundTag tag) {tag.putBoolean("Placed",placed);tag.putInt("BaseY",baseY);tag.putInt("Bottom",bottom);return tag;}
    }
    public static SiteData data(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(SiteData::load,SiteData::new,PigWorldMod.ID+"_star_spring");
    }
    public static boolean protectedAt(Level level,BlockPos pos) {
        if(level.dimension()!=PigWorldMod.WORLD||!(level instanceof ServerLevel server)
                ||pos.getX()<MIN_X||pos.getX()>MAX_X||pos.getZ()<MIN_Z||pos.getZ()>MAX_Z)return false;
        var data=data(server);
        return data.placed&&pos.getY()>=data.bottom&&pos.getY()<=data.baseY+17;
    }
    public static void ensure(ServerLevel level) {
        if(level.dimension()!=PigWorldMod.WORLD)return;
        var data=data(level);if(data.placed)return;
        var template=level.getStructureManager().getOrCreate(PigWorldMod.id("waking_dream_spring"));
        if(template.getSize().getX()!=27||template.getSize().getY()!=15||template.getSize().getZ()!=26)
            throw new IllegalStateException("Missing waking dream spring template");
        // Finish the surrounding terrain before placing the rigid structure.
        for(int cx=-2;cx<=1;cx++)for(int cz=-2;cz<=1;cz++)level.getChunk(cx,cz);
        var terrain=StarSpringTerrain.place(level,template);
        data.baseY=terrain.baseY();data.bottom=terrain.bottom();data.placed=true;data.setDirty();
    }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;
        var level=event.getServer().getLevel(PigWorldMod.WORLD);
        if(level!=null&&!level.players().isEmpty())ensure(level);
    }
    private StarSpringSite(){}
}
