package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.*;
import java.util.List;
import java.util.concurrent.Executor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.world.RandomSequences;
import net.minecraft.world.level.*;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class PigWorldWeatherMixin {
    @ModifyVariable(method="<init>",at=@At("HEAD"),argsOnly=true)
    private static ServerLevelData pigworld$weatherData(ServerLevelData data,MinecraftServer server,Executor executor,LevelStorageSource.LevelStorageAccess storage,ServerLevelData original,ResourceKey<Level> dimension,LevelStem stem,ChunkProgressListener progress,boolean debug,long seed,List<CustomSpawner> spawners,boolean tickTime,RandomSequences sequences){
        return dimension.equals(PigWorldMod.WORLD)?new PigWorldWeather(server.getWorldData(),data):data;
    }
    @Inject(method="<init>",at=@At("RETURN"))
    private void pigworld$loadWeather(CallbackInfo ci){
        var level=(ServerLevel)(Object)this;if(level.getLevelData() instanceof PigWorldWeather data)data.bind(level);
    }
}
