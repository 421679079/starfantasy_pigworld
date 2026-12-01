package com.starfantasy.pigworld.compat.jade;

import com.starfantasy.pigworld.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin
public final class FlyingPigJade implements IWailaPlugin {
    private static final ResourceLocation ID=PigWorldMod.id("flying_pig_owner");
    public void register(IWailaCommonRegistration r){r.registerEntityDataProvider(Data.INSTANCE,FlyingPig.class);}
    public void registerClient(IWailaClientRegistration r){r.registerEntityComponent(Info.INSTANCE,FlyingPig.class);}
    public enum Data implements IServerDataProvider<EntityAccessor> {
        INSTANCE;
        public ResourceLocation getUid(){return ID;}
        public void appendServerData(CompoundTag tag,EntityAccessor accessor){
            var pig=(FlyingPig)accessor.getEntity();
            if(pig.isTamed()){tag.putString("PigOwner",pig.ownerName());tag.putString("PigMode",pig.mode().name().toLowerCase(java.util.Locale.ROOT));}
        }
    }
    public enum Info implements IEntityComponentProvider {
        INSTANCE;
        public ResourceLocation getUid(){return ID;}
        public void appendTooltip(ITooltip tip,EntityAccessor accessor,IPluginConfig config){
            var tag=accessor.getServerData();if(!tag.contains("PigOwner"))return;
            tip.add(Component.translatable("jade.starfantasy_pigworld.owner",tag.getString("PigOwner")));
            tip.add(Component.translatable("jade.starfantasy_pigworld.behavior",Component.translatable("flying_pig.starfantasy_pigworld."+tag.getString("PigMode"))));
        }
    }
}
