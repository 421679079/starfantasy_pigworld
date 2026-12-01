package com.starfantasy.pigworld;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = PigWorldMod.ID)
public class BigPigLove extends Item {
    private static final boolean CURIOS = ModList.get().isLoaded("curios");

    BigPigLove() { super(new Properties().stacksTo(1)); }

    static Item create() {
        return CURIOS ? DivingCurios.guardian() : new BigPigLove();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.starfantasy_pigworld.big_pig_love." + (CURIOS ? "worn" : "held"))
                .withStyle(ChatFormatting.GRAY));
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level().isClientSide || player.tickCount % 50 != 0
                || !player.isAlive() || player.isSpectator()) return;
        var item = PigWorldContent.BIG_PIG_LOVE.get();
        boolean active = CURIOS ? !DivingCurios.wornBy(player, "charm", item).isEmpty()
                : player.getMainHandItem().is(item) || player.getOffhandItem().is(item);
        if (active) {
            if (player.getHealth() < player.getMaxHealth()) player.heal(1.0F);
            if (player.getFoodData().needsFood()) player.getFoodData().eat(1, 0);
        }
    }
}
