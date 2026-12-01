package com.starfantasy.pigworld.pigbin.client;

import com.starfantasy.pigworld.pigbin.block.BigPigBinBlock;
import com.starfantasy.pigworld.pigbin.block.BigPigBinBlockEntity;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

@WailaPlugin
public final class PigBinJadePlugin implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider((IServerDataProvider) PigBinJadeProvider.INSTANCE, BigPigBinBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent((IBlockComponentProvider) PigBinJadeProvider.INSTANCE, BigPigBinBlock.class);
    }
}
