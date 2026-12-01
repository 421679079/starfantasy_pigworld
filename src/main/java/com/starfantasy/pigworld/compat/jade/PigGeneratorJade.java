package com.starfantasy.pigworld.compat.jade;

import com.starfantasy.pigworld.PigWorldMod;
import com.starfantasy.pigworld.generator.PigGeneratorBlock;
import com.starfantasy.pigworld.generator.PigGeneratorBlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin
public final class PigGeneratorJade implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(Progress.INSTANCE, PigGeneratorBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Progress.INSTANCE, PigGeneratorBlock.class);
    }

    private enum Progress implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        private static final ResourceLocation ID = PigWorldMod.id("pig_generator_progress");
        private static final String PROGRESS_KEY = "PigGeneratorProgress";

        @Override public ResourceLocation getUid() { return ID; }

        // Jade's container contents use priority 1000 and the mod name uses 9999.
        @Override public int getDefaultPriority() { return 1001; }

        @Override
        public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof PigGeneratorBlockEntity generator) {
                tag.putInt(PROGRESS_KEY, generator.productionPercent());
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (data.contains(PROGRESS_KEY, Tag.TAG_INT)) {
                tooltip.add(Component.translatable("jade.starfantasy_pigworld.pig_generator.progress",
                        data.getInt(PROGRESS_KEY)));
            }
        }
    }
}
