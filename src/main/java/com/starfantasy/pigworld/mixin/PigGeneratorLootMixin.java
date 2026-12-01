package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.PigWorldContent;
import com.starfantasy.pigworld.PigWorldMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.common.util.FakePlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LootTable.class)
public abstract class PigGeneratorLootMixin {
    @Unique
    private static final String PIGWORLD_GENERATOR_CLAIMED = "starfantasy_pigworld:pig_generator_chest_claimed";

    @Inject(method = "fill", at = @At("RETURN"))
    private void pigworld$addGenerator(Container inventory, LootParams params, long seed, CallbackInfo ci) {
        if (!params.getLevel().dimension().equals(PigWorldMod.WORLD)
                || !(params.getOptionalParameter(LootContextParams.THIS_ENTITY) instanceof ServerPlayer player)
                || player.serverLevel() != params.getLevel() || player.isSpectator() || player instanceof FakePlayer) {
            return;
        }

        // The mast cache holds exactly one book.
        if ((Object)this == params.getLevel().getServer().getLootData().getLootTable(
                com.starfantasy.pigworld.GreatPigShipStructure.MAST_LOOT)) return;
        var data = player.getPersistentData();
        var persisted = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (persisted.getBoolean(PIGWORLD_GENERATOR_CLAIMED)) return;

        Container chest = pigworld$chestInventory(inventory, params);
        if (chest == null || player.getRandom().nextInt(10) != 0) return;

        var reward = new ItemStack(PigWorldContent.PIG_GENERATOR_ITEM.get());
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            if (!chest.getItem(slot).isEmpty() || !chest.canPlaceItem(slot, reward)) continue;
            chest.setItem(slot, reward);
            if (chest.getItem(slot).is(reward.getItem())) {
                chest.setChanged();
                persisted.putBoolean(PIGWORLD_GENERATOR_CLAIMED, true);
                data.put(Player.PERSISTED_NBT_TAG, persisted);
                return;
            }
        }
    }

    @Unique
    private static Container pigworld$chestInventory(Container inventory, LootParams params) {
        var level = params.getLevel();
        if (!(inventory instanceof ChestBlockEntity chest)) {
            // Lootr fills a personal inventory at the position of its physical chest.
            var origin = params.getOptionalParameter(LootContextParams.ORIGIN);
            if (origin == null) return null;
            var pos = BlockPos.containing(origin);
            return level.hasChunkAt(pos) && level.getBlockState(pos).getBlock() instanceof ChestBlock ? inventory : null;
        }

        var state = chest.getBlockState();
        if (state.getBlock() instanceof ChestBlock block && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            var pos = chest.getBlockPos();
            var otherPos = pos.relative(ChestBlock.getConnectedDirection(state));
            if (level.hasChunkAt(otherPos)
                    && level.getBlockEntity(otherPos) instanceof ChestBlockEntity other
                    && ChestBlock.getContainer(block, state, level, pos, false) instanceof CompoundContainer pair) {
                // A double chest rolls after the last half has finished generating its loot.
                return ((RandomizableContainerLootAccessor) other).pigworld$lootTable() == null ? pair : null;
            }
        }
        return inventory;
    }
}
