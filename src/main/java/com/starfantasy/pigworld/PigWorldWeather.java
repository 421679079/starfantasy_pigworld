package com.starfantasy.pigworld;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.*;

/** Keep vanilla clocks/rules but give Pigworld writable, dimension-local weather. */
public final class PigWorldWeather extends DerivedLevelData {
    private Weather weather;
    public PigWorldWeather(WorldData world,ServerLevelData wrapped){
        super(world,wrapped);weather=new Weather();
        weather.rain=wrapped.isRaining();weather.thunder=wrapped.isThundering();
        weather.rainTime=wrapped.getRainTime();weather.thunderTime=wrapped.getThunderTime();weather.clearTime=wrapped.getClearWeatherTime();weather.setDirty();
    }
    public void bind(ServerLevel level){
        var initial=weather;weather=level.getDataStorage().computeIfAbsent(Weather::load,()->initial,PigWorldMod.ID+"_weather");
        level.setRainLevel(weather.rain?1:0);level.setThunderLevel(weather.thunder?1:0);
    }
    @Override public boolean isRaining(){return weather.rain;}
    @Override public boolean isThundering(){return weather.thunder;}
    @Override public int getRainTime(){return weather.rainTime;}
    @Override public int getThunderTime(){return weather.thunderTime;}
    @Override public int getClearWeatherTime(){return weather.clearTime;}
    @Override public void setRaining(boolean value){if(weather.rain!=value){weather.rain=value;weather.setDirty();}}
    @Override public void setThundering(boolean value){if(weather.thunder!=value){weather.thunder=value;weather.setDirty();}}
    @Override public void setRainTime(int value){if(weather.rainTime!=value){weather.rainTime=value;weather.setDirty();}}
    @Override public void setThunderTime(int value){if(weather.thunderTime!=value){weather.thunderTime=value;weather.setDirty();}}
    @Override public void setClearWeatherTime(int value){if(weather.clearTime!=value){weather.clearTime=value;weather.setDirty();}}
    private static final class Weather extends SavedData {
        boolean rain,thunder;int rainTime,thunderTime,clearTime;
        static Weather load(CompoundTag tag){var w=new Weather();w.rain=tag.getBoolean("Rain");w.thunder=tag.getBoolean("Thunder");w.rainTime=tag.getInt("RainTime");w.thunderTime=tag.getInt("ThunderTime");w.clearTime=tag.getInt("ClearTime");return w;}
        @Override public CompoundTag save(CompoundTag tag){tag.putBoolean("Rain",rain);tag.putBoolean("Thunder",thunder);tag.putInt("RainTime",rainTime);tag.putInt("ThunderTime",thunderTime);tag.putInt("ClearTime",clearTime);return tag;}
    }
}
