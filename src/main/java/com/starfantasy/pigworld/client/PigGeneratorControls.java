package com.starfantasy.pigworld.client;

import com.starfantasy.pigworld.PigWorldMod;
import com.starfantasy.pigworld.generator.PigGeneratorItem;
import com.starfantasy.pigworld.generator.PigGeneratorNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = PigWorldMod.ID, value = Dist.CLIENT)
public final class PigGeneratorControls {
    private static boolean attackStarted;
    private static boolean consumingAttack;

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void attack(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) return;
        Minecraft client = Minecraft.getInstance();
        var player = client.player;
        if (player == null) return;
        // Forge calls this hook for both the initial click and the held mining input.
        boolean first = !attackStarted;
        attackStarted = true;
        if (!consumingAttack) {
            if (!PigGeneratorItem.isReleaseMode(player)) return;
            consumingAttack = true;
            if (client.gameMode != null) client.gameMode.stopDestroyBlock();
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        if (first && PigGeneratorItem.hasCapturedEntity(player.getMainHandItem())
                && client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            int slot = player.getInventory().selected;
            player.connection.send(new ServerboundSetCarriedItemPacket(slot));
            PigGeneratorNetwork.requestRelease(hit.getBlockPos(), hit.getDirection(), slot);
        }
    }

    @SubscribeEvent
    public static void mouseReleased(InputEvent.MouseButton.Post event) {
        if (attackStarted && event.getAction() == GLFW.GLFW_RELEASE
                && Minecraft.getInstance().options.keyAttack.matchesMouse(event.getButton())) resetAttack();
    }

    @SubscribeEvent
    public static void keyReleased(InputEvent.Key event) {
        if (attackStarted && event.getAction() == GLFW.GLFW_RELEASE
                && Minecraft.getInstance().options.keyAttack.matches(event.getKey(), event.getScanCode())) resetAttack();
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !attackStarted) return;
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || !client.options.keyAttack.isDown()) resetAttack();
    }

    private static void resetAttack() {
        attackStarted = false;
        consumingAttack = false;
    }
}
