package com.starfantasy.pigworld.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.pigworld.generator.PigGeneratorBlock;
import com.starfantasy.pigworld.generator.PigGeneratorBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class PigGeneratorRenderer implements BlockEntityRenderer<PigGeneratorBlockEntity> {
    private final EntityRenderDispatcher entities;

    public PigGeneratorRenderer(BlockEntityRendererProvider.Context context) {
        entities = context.getEntityRenderer();
    }

    @Override
    public void render(PigGeneratorBlockEntity generator, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight, int overlay) {
        Entity preview = generator.displayEntity();
        if (preview == null) return;
        Direction facing = generator.getBlockState().getValue(PigGeneratorBlock.FACING);
        float yaw = facing.toYRot();
        face(preview, yaw);
        float scale = generator.displayScale();
        pose.pushPose();
        pose.translate(0.5 + facing.getStepX() * 0.058, 2.72 / 16, 0.5 + facing.getStepZ() * 0.058);
        pose.scale(scale, scale, scale);
        entities.getRenderer(preview).render(preview, yaw, 0, pose, buffers, packedLight);
        pose.popPose();
    }

    static void face(Entity preview, float yaw) {
        preview.setYRot(yaw);
        preview.yRotO = yaw;
        if (preview instanceof LivingEntity living) {
            living.yBodyRot = living.yBodyRotO = yaw;
            living.yHeadRot = living.yHeadRotO = yaw;
        }
    }
}
