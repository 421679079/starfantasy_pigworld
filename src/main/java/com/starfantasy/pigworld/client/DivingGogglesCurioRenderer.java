package com.starfantasy.pigworld.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starfantasy.pigworld.PigWorldContent;
import com.starfantasy.pigworld.PigWorldMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

final class DivingGogglesCurioRenderer implements ICurioRenderer {
    private static final ResourceLocation TEXTURE = PigWorldMod.id("textures/models/armor/diving_goggles_layer_1.png");
    private final ModelPart goggles = Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR).getChild("head");

    static void register() {
        CuriosRendererRegistry.register(PigWorldContent.DIVING_GOGGLES.get(), DivingGogglesCurioRenderer::new);
    }

    @Override public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext slot,
            PoseStack pose, RenderLayerParent<T, M> parent, MultiBufferSource buffers, int light,
            float limbSwing, float swingAmount, float partialTick, float age, float yaw, float pitch) {
        if (parent.getModel() instanceof HumanoidModel<?> humanoid) {
            goggles.copyFrom(humanoid.head);
            // Leave clearance for a helmet worn in the independent vanilla armor slot.
            goggles.xScale *= 1.025F;
            goggles.yScale *= 1.025F;
            goggles.zScale *= 1.025F;
            var vertices = ItemRenderer.getArmorFoilBuffer(buffers, RenderType.armorCutoutNoCull(TEXTURE), false, stack.hasFoil());
            goggles.render(pose, vertices, light, OverlayTexture.NO_OVERLAY);
        }
    }
}
