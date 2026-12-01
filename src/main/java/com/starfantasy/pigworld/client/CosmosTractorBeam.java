package com.starfantasy.pigworld.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.pigworld.CosmosPig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class CosmosTractorBeam {
    private static final RenderType LIGHT = RenderType.entityTranslucentEmissive(CosmosPigRenderer.asset("white"), false);
    private static final int MAX_BEAMS = 8, SEGMENTS = 24;
    // Render-thread scratch space shared by all rings. Distant rings use every second sample.
    private static final Vec3[] starts = new Vec3[MAX_BEAMS];
    private static final double[] priorities = new double[MAX_BEAMS];
    private static final float[] cos = new float[SEGMENTS], sin = new float[SEGMENTS];
    private static final float[] radialWidth = new float[SEGMENTS], axialWidth = new float[SEGMENTS];
    static {
        for (int i = 0; i < SEGMENTS; i++) {
            double angle = i * Math.PI * 2 / SEGMENTS;
            cos[i] = (float)Math.cos(angle);
            sin[i] = (float)Math.sin(angle);
        }
    }

    static void render(RenderLevelStageEvent event, Minecraft mc, MultiBufferSource buffers, Vec3 center, float range) {
        Vec3 camera = event.getCamera().getPosition();
        int count = 0;
        for (var player : mc.level.players()) {
            if (!player.isAlive()) continue;
            Vec3 feet = player.getPosition(event.getPartialTick());
            if (center.distanceToSqr(feet) > range * range) continue;
            Vec3 start = feet.add(0, player.getBbHeight() * .5, 0);
            if (!event.getFrustum().isVisible(new AABB(start, center).inflate(4))) continue;
            Vec3 delta = center.subtract(start);
            if (delta.lengthSqr() < .01) continue;
            double t = Mth.clamp(camera.subtract(start).dot(delta) / delta.lengthSqr(), 0, 1);
            double priority = player == mc.player ? -1 : camera.distanceToSqr(start.add(delta.scale(t)));
            int slot = count;
            while (slot > 0 && priority < priorities[slot - 1]) slot--;
            if (slot == MAX_BEAMS) continue;
            count = Math.min(count + 1, MAX_BEAMS);
            for (int i = count - 1; i > slot; i--) {
                starts[i] = starts[i - 1];
                priorities[i] = priorities[i - 1];
            }
            starts[slot] = start;
            priorities[slot] = priority;
        }
        if (count == 0) return;
        var out = buffers.getBuffer(LIGHT);
        float phase = ((mc.level.getGameTime() % 64) + event.getPartialTick()) / 64F;
        for (int i = 0; i < count; i++) {
            beam(event.getPoseStack(), out, camera, starts[i], center, phase, priorities[i]);
        }
    }

    private static void beam(PoseStack pose, VertexConsumer out, Vec3 camera, Vec3 player, Vec3 center,
                             float phase, double distanceSq) {
        Vec3 delta = center.subtract(player);
        float length = (float)delta.length();
        Vec3 axis = delta.scale(1 / length);
        Vec3 origin = player.subtract(axis.scale(1.1)).subtract(camera);
        var orientation = new Quaternionf().rotationTo(0, 0, 1, (float)axis.x, (float)axis.y, (float)axis.z);
        pose.pushPose();
        pose.translate(origin.x, origin.y, origin.z);
        pose.mulPose(orientation);
        var eye = new Vector3f((float)-origin.x, (float)-origin.y, (float)-origin.z);
        orientation.conjugate().transform(eye);
        // End inside the giant body; avoid spending most of a short beam behind its opaque surface.
        float span = length + 1.1F - Math.min(length * .45F, CosmosPig.SCALE * .26F);
        float wide = Mth.clamp(1.45F + span * .009F, 1.45F, 2.8F), narrow = .22F;
        int rings = distanceSq < 32 * 32 ? 7 : distanceSq < 64 * 64 ? 5 : 3;
        int stride = rings == 3 ? 2 : 1;
        // One open, faint sleeve with a soft entrance. The player sits just inside its wide end.
        float entrance = Math.min(1.1F, span * .12F);
        float lip = Mth.lerp(entrance / span, wide, narrow);
        for (int i = 0; i < SEGMENTS; i += 2) {
            int j = (i + 2) % SEGMENTS;
            sleeve(pose, out, i, j, 0, wide, 0, entrance, lip, .048F);
            sleeve(pose, out, i, j, entrance, lip, .048F, span, narrow, .018F);
        }
        for (int i = 0; i < rings; i++) {
            float u = (phase + (float)i / rings) % 1;
            float z = span * u;
            float radius = Mth.lerp(u, wide, narrow);
            float fade = Math.min(1, Math.min(u / .065F, (1 - u) / .10F));
            ring(pose, out, eye, radius, z, stride, fade);
        }
        pose.popPose();
    }

    private static void sleeve(PoseStack pose, VertexConsumer out, int i, int j, float z0, float r0, float a0,
                               float z1, float r1, float a1) {
        point(pose, out, i, r0, z0, a0, false);
        point(pose, out, j, r0, z0, a0, false);
        point(pose, out, j, r1, z1, a1, false);
        point(pose, out, i, r1, z1, a1, false);
    }

    private static void ring(PoseStack pose, VertexConsumer out, Vector3f eye, float radius, float z, int stride, float fade) {
        float depth = eye.z - z;
        float width = Math.min(radius * .20F, .065F + .0035F * eye.distance(0, 0, z));
        for (int i = 0; i < SEGMENTS; i += stride) {
            // Cross the ring tangent with the view ray: the outline has thickness even seen edge-on.
            float axial = radius - eye.x * cos[i] - eye.y * sin[i];
            float scale = width / (float)Math.sqrt(Math.max(1e-8F, depth * depth + axial * axial));
            radialWidth[i] = depth * scale;
            axialWidth[i] = axial * scale;
        }
        for (int i = 0; i < SEGMENTS; i += stride) {
            int j = (i + stride) % SEGMENTS;
            band(pose, out, i, j, radius, z, -1, 0, -.22F, fade * .82F);
            band(pose, out, i, j, radius, z, -.22F, fade * .82F, .22F, fade * .82F);
            band(pose, out, i, j, radius, z, .22F, fade * .82F, 1, 0);
        }
    }

    private static void band(PoseStack pose, VertexConsumer out, int i, int j, float radius, float z,
                             float w0, float a0, float w1, float a1) {
        edge(pose, out, i, radius, z, w0, a0);
        edge(pose, out, j, radius, z, w0, a0);
        edge(pose, out, j, radius, z, w1, a1);
        edge(pose, out, i, radius, z, w1, a1);
    }

    private static void edge(PoseStack pose, VertexConsumer out, int i, float radius, float z, float scale, float alpha) {
        point(pose, out, i, radius + radialWidth[i] * scale, z + axialWidth[i] * scale, alpha, alpha > 0);
    }

    private static void point(PoseStack pose, VertexConsumer out, int i, float radius, float z, float alpha, boolean bright) {
        CosmosPigRenderer.vertex(pose, out, radius * cos[i], radius * sin[i], z, .5F, .5F,
                bright ? .68F : .27F, bright ? .94F : .72F, 1, alpha);
    }

    private CosmosTractorBeam() {}
}
