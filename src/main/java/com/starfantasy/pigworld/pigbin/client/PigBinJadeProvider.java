package com.starfantasy.pigworld.pigbin.client;

import com.starfantasy.pigworld.pigbin.PigBinModule;
import com.starfantasy.pigworld.pigbin.block.BigPigBinBlockEntity;
import com.starfantasy.pigworld.pigbin.config.PigBinConfig;
import com.starfantasy.pigworld.pigbin.data.PigBinData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public enum PigBinJadeProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
    INSTANCE;

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        CompoundTag data = accessor.getServerData();
        if (data.contains("OwnerName")) {
            tooltip.add(Component.translatable("jade.starfantasy_pigworld.big_pig_bin.owner", data.getString("OwnerName")));
        }
        if (data.contains("Balance")) {
            tooltip.add(Component.translatable("jade.starfantasy_pigworld.big_pig_bin.balance", PigBinConfig.formatMoney(data.getLong("Balance"))));
        }
    }

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (!(accessor.getBlockEntity() instanceof BigPigBinBlockEntity bin) || bin.ownerId() == null) {
            return;
        }
        data.putString("OwnerName", bin.ownerName().isBlank() ? "???" : bin.ownerName());
        data.putLong("Balance", PigBinData.get(accessor.getLevel().getServer()).balance(bin.ownerId()));
    }

    @Override
    public ResourceLocation getUid() {
        return new ResourceLocation(PigBinModule.MOD_ID, "big_pig_bin");
    }
}
