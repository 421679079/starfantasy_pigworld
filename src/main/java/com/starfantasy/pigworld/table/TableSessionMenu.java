package com.starfantasy.pigworld.table;

import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

public class TableSessionMenu extends AbstractContainerMenu {
    private static final int RESULT_BASE = 120;
    private static final int BEST = 0, REWARDS = 1;
    private final SimpleContainerData info = new SimpleContainerData(2);
    private final GameTableEntity table;
    private final UUID owner;
    private boolean settled;

    public TableSessionMenu(MenuType<?> type, int id, Inventory inventory, GameTableEntity table) {
        super(type, id);
        this.table = table;
        owner = inventory.player.getUUID();
        if (table != null) {
            info.set(BEST, table.best(owner));
            info.set(REWARDS, table.rewardsEnabled() ? 1 : 0);
        }
        addDataSlots(info);
    }

    public int best() { return info.get(BEST); }
    public boolean rewardsEnabled() { return info.get(REWARDS) != 0; }
    public static int resultButton(int stars) { return RESULT_BASE + stars; }

    @Override public final boolean clickMenuButton(Player player, int button) {
        if (table == null || settled || button <= RESULT_BASE || button > RESULT_BASE + 3
                || player.containerMenu != this || !owner.equals(player.getUUID()) || !stillValid(player)
                || !(table.getLevel() instanceof ServerLevel level)) return false;
        settled = true;
        table.complete(level, owner, button - RESULT_BASE);
        info.set(BEST, table.best(owner));
        return true;
    }

    @Override public boolean stillValid(Player player) {
        return table == null || (!table.isRemoved() && player.level() == table.getLevel() && !player.isSpectator()
                && table.getBlockPos().distToCenterSqr(player.position()) <= 64);
    }

    @Override public void removed(Player player) {
        super.removed(player);
        if (settled && !table.isRemoved() && table.getLevel() instanceof ServerLevel level) table.pay(level, owner);
    }

    @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
}
