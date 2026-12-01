package com.starfantasy.pigworld.compat.jade;

import com.starfantasy.pigworld.GameTableBlock;
import com.starfantasy.pigworld.PigWorldMod;
import com.starfantasy.pigworld.table.GameTableEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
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
public final class GameTableJade implements IWailaPlugin, IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
    private static final ResourceLocation ID = PigWorldMod.id("game_table_score");
    private static final String GAME = "PigworldTableTitle", BEST = "PigworldTableBest";

    @Override public ResourceLocation getUid() { return ID; }

    @Override public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(this, GameTableEntity.class);
    }

    @Override public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(this, GameTableBlock.class);
    }

    @Override public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (accessor.getBlockEntity() instanceof GameTableEntity table) {
            var game = table.assignedGame();
            if (game != null) data.putString(GAME, game.titleKey());
            data.putByte(BEST, (byte)table.best(accessor.getPlayer().getUUID()));
        }
    }

    @Override public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        var data = accessor.getServerData();
        if (!data.contains(BEST, Tag.TAG_BYTE)) return;
        if (data.contains(GAME, Tag.TAG_STRING)) tooltip.add(Component.translatable(data.getString(GAME)));
        int best = Mth.clamp(data.getByte(BEST), 0, 3);
        var stars = Component.empty()
                .append(Component.literal("★".repeat(best)).withStyle(style -> style.withColor(0xffd557)))
                .append(Component.literal("★".repeat(3 - best)).withStyle(style -> style.withColor(0x777780)));
        tooltip.add(Component.translatable("jade.starfantasy_pigworld.game_table.best", stars));
    }
}
