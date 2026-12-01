package com.starfantasy.pigworld.pigbin.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starfantasy.pigworld.pigbin.item.EntityIconItem;
import com.starfantasy.pigworld.client.PigWorldPigRenderer;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Quaternionf;
import org.jetbrains.annotations.Nullable;

public final class EntityIconRenderer extends BlockEntityWithoutLevelRenderer {
    private static final int ENTITY_ICON_LIGHT = 15728880;
    private static final float DEFAULT_SCALE = 1.0F;
    private static final float DEFAULT_YAW = -45.0F;
    private static final float DEFAULT_PITCH = 0.0F;
    private static final float DEFAULT_ROLL = 0.0F;
    private static final float DEFAULT_OFFSET_X = 0.0F;
    private static final float DEFAULT_OFFSET_Y = 0.0F;
    private static final float DEFAULT_OFFSET_Z = 0.0F;

    private record IconKey(ResourceLocation type, CompoundTag data) {}
    private final Map<IconKey, Entity> entityCache = new LinkedHashMap<>(16, .75F, true);
    private Level cachedLevel;
    private int fallbackTicks;

    public EntityIconRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        ResourceLocation entityId = EntityIconItem.getDisplayEntityId(stack);
        if (entityId == null) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Level level = minecraft.level;
        if (level == null) {
            return;
        }

        CompoundTag tag = stack.getTag();
        CompoundTag entityData = tag == null ? new CompoundTag() : tag.getCompound(EntityIconItem.TAG_ENTITY_DATA);
        Entity entity = getOrCreateEntity(level, entityId, entityData);
        if (entity == null) {
            return;
        }

        float scale = readFloat(tag, EntityIconItem.TAG_ENTITY_SCALE, DEFAULT_SCALE);
        float pitch = readFloat(tag, EntityIconItem.TAG_ENTITY_PITCH, DEFAULT_PITCH);
        float yaw = readFloat(tag, EntityIconItem.TAG_ENTITY_YAW, DEFAULT_YAW);
        float roll = readFloat(tag, EntityIconItem.TAG_ENTITY_ROLL, DEFAULT_ROLL);
        boolean followMouse = readBoolean(tag, EntityIconItem.TAG_ENTITY_FOLLOW_MOUSE, true);

        float offsetX = readFloat(tag, EntityIconItem.TAG_ENTITY_OFFSET_X, DEFAULT_OFFSET_X);
        float offsetY = readFloat(tag, EntityIconItem.TAG_ENTITY_OFFSET_Y, DEFAULT_OFFSET_Y);
        float offsetZ = readFloat(tag, EntityIconItem.TAG_ENTITY_OFFSET_Z, DEFAULT_OFFSET_Z);

        double mouseX = 0.0D;
        double mouseY = 0.0D;
        if (context == ItemDisplayContext.GUI) {
            MouseHandler mouseHandler = minecraft.mouseHandler;
            Window window = minecraft.getWindow();
            mouseX = mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth();
            mouseY = mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight();
        }

        poseStack.pushPose();
        poseStack.translate(0.5F + offsetX, offsetY, offsetZ);
        poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        drawEntityOnScreen(poseStack, scale, followMouse, pitch, yaw, roll, (float) mouseX, (float) mouseY, entity,
                readBoolean(tag, EntityIconItem.TAG_CREAM_PIG, false));
        poseStack.popPose();
    }

    @Nullable
    private Entity getOrCreateEntity(Level level, ResourceLocation entityId, CompoundTag entityData) {
        if (cachedLevel != level) {
            entityCache.clear();
            cachedLevel = level;
        }
        // Professions share an entity type, so the cache key includes a snapshot of entity NBT.
        IconKey key = new IconKey(entityId, entityData.copy());
        Entity cached = entityCache.get(key);
        if (cached != null) {
            return cached;
        }

        EntityType<?> entityType = ForgeRegistries.ENTITY_TYPES.getValue(entityId);
        if (entityType == null) {
            return null;
        }

        Entity entity = entityType.create(level);
        if (entity == null) {
            return null;
        }

        if (!entityData.isEmpty()) {
            CompoundTag state = new CompoundTag();
            entity.saveWithoutId(state);
            state.merge(entityData.copy());
            entity.load(state);
        }

        entity.setNoGravity(true);
        entity.moveTo(0.0D, 0.0D, 0.0D, 0.0F, 0.0F);
        if (entity instanceof Mob mob) {
            mob.setNoAi(true);
        }
        if (entityCache.size() >= 128) entityCache.remove(entityCache.keySet().iterator().next());
        entityCache.put(key, entity);
        return entity;
    }

    private void drawEntityOnScreen(PoseStack poseStack, float scale, boolean followMouse, double pitch, double yaw, double roll, float mouseX, float mouseY, Entity entity, boolean creamPig) {
        float lookYaw = (float) Math.atan(-mouseX / 40.0F);
        float lookPitch = (float) Math.atan(mouseY / 40.0F);

        poseStack.scale(scale, scale, scale);
        entity.setCustomNameVisible(false);

        Minecraft minecraft = Minecraft.getInstance();
        float partialTicks = minecraft.isPaused() ? 0.0F : minecraft.getFrameTime();
        int ticks = minecraft.player == null || minecraft.isPaused() ? ++fallbackTicks : minecraft.player.tickCount;

        Quaternionf poseRotation = Axis.ZP.rotationDegrees(180.0F);
        Quaternionf cameraRotation = Axis.XP.rotationDegrees(20.0F);

        if (followMouse) {
            float entityYaw = lookYaw * 45.0F;
            setEntityAngles(entity, entityYaw, 0.0F, ticks);
            cameraRotation = Axis.XP.rotationDegrees(lookPitch * 20.0F);
            poseRotation.mul(cameraRotation);
        } else {
            setEntityAngles(entity, 0.0F, 0.0F, ticks);
        }

        poseStack.mulPose(poseRotation);
        poseStack.mulPose(Axis.XP.rotationDegrees((float) -pitch));
        poseStack.mulPose(Axis.YP.rotationDegrees((float) yaw));
        poseStack.mulPose(Axis.ZP.rotationDegrees((float) roll));

        EntityRenderDispatcher dispatcher = minecraft.getEntityRenderDispatcher();
        cameraRotation.conjugate();
        dispatcher.overrideCameraOrientation(cameraRotation);
        dispatcher.setRenderShadow(false);

        MultiBufferSource.BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
        try {
            RenderSystem.runAsFancy(() -> {
                if (creamPig && entity instanceof Pig pig && dispatcher.getRenderer(pig) instanceof PigWorldPigRenderer renderer) {
                    renderer.renderCreamIcon(pig, partialTicks, poseStack, bufferSource, ENTITY_ICON_LIGHT);
                } else {
                    dispatcher.render(entity, 0.0D, 0.0D, 0.0D, 0.0F, partialTicks, poseStack, bufferSource, ENTITY_ICON_LIGHT);
                }
            });
            bufferSource.endBatch();
        } finally {
            dispatcher.setRenderShadow(true);
        }

        setEntityAngles(entity, 0.0F, 0.0F, 0);
        RenderSystem.applyModelViewMatrix();
        Lighting.setupFor3DItems();
    }

    private static void setEntityAngles(Entity entity, float yaw, float pitch, int ticks) {
        entity.tickCount = ticks;
        entity.setYRot(yaw);
        entity.setYHeadRot(yaw);
        entity.setYBodyRot(yaw);
        entity.setXRot(pitch);
        if (entity instanceof LivingEntity living) {
            living.yBodyRot = yaw;
            living.yBodyRotO = yaw;
            living.yHeadRot = yaw;
            living.yHeadRotO = yaw;
        }
    }

    private static float readFloat(@Nullable CompoundTag tag, String key, float fallback) {
        if (tag != null && tag.contains(key, Tag.TAG_ANY_NUMERIC)) {
            return tag.getFloat(key);
        }
        return fallback;
    }

    private static boolean readBoolean(@Nullable CompoundTag tag, String key, boolean fallback) {
        if (tag != null && tag.contains(key, Tag.TAG_ANY_NUMERIC)) {
            return tag.getBoolean(key);
        }
        return fallback;
    }
}
