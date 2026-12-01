package com.starfantasy.pigworld.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.datafixers.util.Either;
import com.mojang.math.Axis;
import com.starfantasy.pigworld.PigWorldMod;
import com.starfantasy.pigworld.generator.PigGeneratorItem;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid = PigWorldMod.ID, value = Dist.CLIENT)
public final class PigGeneratorTooltip implements ClientTooltipComponent {
    private static final int WIDTH = 44;
    private static final int HEIGHT = 34;
    private static final long ROTATION_MILLIS = 16_000;
    private static final PigGeneratorTooltip EMPTY = new PigGeneratorTooltip(null);
    private static @Nullable ClientLevel cachedLevel;
    private static @Nullable CompoundTag cachedData;
    private static PigGeneratorTooltip cachedTooltip = EMPTY;
    private final @Nullable Entity entity;
    private long rotationStart;
    private long lastDraw;

    private PigGeneratorTooltip(@Nullable Entity entity) {
        this.entity = entity;
        if (entity == null) return;
        entity.setCustomNameVisible(false);
        entity.setInvisible(false);
        entity.setXRot(0);
        entity.xRotO = 0;
        PigGeneratorRenderer.face(entity, 0);
    }

    public static PigGeneratorTooltip create(PigGeneratorItem.EntityPreview preview) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return EMPTY;
        CompoundTag data = preview.data();
        if (level != cachedLevel || !data.equals(cachedData)) {
            cachedLevel = level;
            cachedData = data.copy();
            cachedTooltip = EntityType.create(cachedData, level).map(PigGeneratorTooltip::new).orElse(EMPTY);
        }
        return cachedTooltip;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void addEntityLabels(RenderTooltipEvent.GatherComponents event) {
        var elements = event.getTooltipElements();
        for (int index = 0; index < elements.size(); index++) {
            if (!(elements.get(index).right().orElse(null) instanceof PigGeneratorItem.EntityPreview preview)) continue;
            ResourceLocation id = ResourceLocation.tryParse(preview.data().getString("id"));
            if (id == null) return;
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
            if (type == null) return;
            elements.add(index, Either.left(type.getDescription().copy().withStyle(ChatFormatting.GRAY)));
            return;
        }
    }

    @SubscribeEvent
    public static void clearCache(ClientPlayerNetworkEvent.LoggingOut event) {
        cachedLevel = null;
        cachedData = null;
        cachedTooltip = EMPTY;
    }

    @Override public int getWidth(Font font) { return entity == null ? 0 : WIDTH; }
    @Override public int getHeight() { return entity == null ? 0 : HEIGHT; }

    @Override
    public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
        if (entity == null) return;
        float size = Math.max(0.3F, Math.max(entity.getBbWidth(), entity.getBbHeight()));
        float scale = 20 / size;
        long now = Util.getMillis();
        if (now - lastDraw > 500) rotationStart = now;
        lastDraw = now;
        float yaw = 152 + ((now - rotationStart) % ROTATION_MILLIS) * (360F / ROTATION_MILLIS);
        var pose = graphics.pose();
        // Tooltip text is batched before the image pass. Draw it before clipping the model.
        graphics.flush();
        graphics.enableScissor(x, y, x + WIDTH, y + HEIGHT);
        pose.pushPose();
        try {
            pose.translate(x + WIDTH / 2.0, y + HEIGHT - 5, 50);
            pose.mulPoseMatrix(new Matrix4f().scaling(scale, scale, -scale));
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            pose.mulPose(Axis.XP.rotationDegrees(-18));
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            Lighting.setupForEntityInInventory();
            var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
            renderer.render(entity, 0, 0, pose, graphics.bufferSource(), LightTexture.FULL_BRIGHT);
            graphics.flush();
        } finally {
            pose.popPose();
            graphics.disableScissor();
            Lighting.setupFor3DItems();
        }
    }
}
