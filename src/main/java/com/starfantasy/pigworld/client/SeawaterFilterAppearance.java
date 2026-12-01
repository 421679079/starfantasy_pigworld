package com.starfantasy.pigworld.client;

import com.mojang.logging.LogUtils;
import com.starfantasy.pigworld.PigWorldContent;
import com.starfantasy.pigworld.PigWorldMod;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = PigWorldMod.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SeawaterFilterAppearance {
    private static final int DEFAULT_WATER = 0x3F76E4;

    @SubscribeEvent
    public static void blockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> level == null || pos == null ? DEFAULT_WATER
                : BiomeColors.getAverageWaterColor(level, pos), PigWorldContent.SEAWATER_FILTER.get());
    }

    @SubscribeEvent
    public static void itemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> DEFAULT_WATER, PigWorldContent.SEAWATER_FILTER.get());
    }

    @SubscribeEvent
    public static void shaderMaterials(ModelEvent.ModifyBakingResult event) {
        if (!ModList.get().isLoaded("oculus") || !ModList.get().isLoaded("embeddium")) return;
        try {
            var shader = new WaterMaterial();
            for (var state : PigWorldContent.SEAWATER_FILTER.get().getStateDefinition().getPossibleStates()) {
                event.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(state),
                        (key, model) -> new TankModel(model, shader));
            }
        } catch (ReflectiveOperationException | LinkageError unsupportedVersion) {
            LogUtils.getLogger().warn("Seawater filter will use the regular translucent water material", unsupportedVersion);
        }
    }

    private static final class TankModel extends BakedModelWrapper<BakedModel> {
        private final WaterMaterial shader;

        TankModel(BakedModel model, WaterMaterial shader) {
            super(model);
            this.shader = shader;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
                                        ModelData data, @Nullable RenderType layer) {
            var quads = originalModel.getQuads(state, side, random, data, layer);
            if (state != null && layer != null && !quads.isEmpty()) {
                // Glass is grouped by outer face. The only unculled translucent batch is the inset water.
                boolean water = layer == RenderType.translucent() && side == null && quads.get(0).getTintIndex() == 0;
                shader.select(state, water);
            }
            return quads;
        }
    }

    // Model baking resolves the optional Oculus and Embeddium hooks once per resource reload.
    private static final class WaterMaterial {
        private final MethodHandle extendedFormat;
        private final MethodHandle getContext;
        private final MethodHandle setMaterial;
        private volatile boolean disabled;

        WaterMaterial() throws ReflectiveOperationException {
            var lookup = MethodHandles.publicLookup();
            var loader = getClass().getClassLoader();
            var settings = Class.forName("net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings", false, loader);
            var builds = Class.forName("org.embeddedt.embeddium.impl.render.chunk.compile.GlobalChunkBuildContext", false, loader);
            var extension = Class.forName("net.irisshaders.iris.compat.sodium.impl.block_context.ChunkBuildBuffersExt", false, loader);
            extendedFormat = lookup.unreflect(settings.getMethod("shouldUseExtendedVertexFormat"))
                    .bindTo(settings.getField("INSTANCE").get(null));
            var get = builds.getMethod("get");
            getContext = lookup.unreflect(get).asType(MethodType.methodType(Object.class));
            var buffers = lookup.unreflectGetter(get.getReturnType().getField("buffers"));
            var material = lookup.unreflect(extension.getMethod("iris$setMaterialId", BlockState.class, short.class, byte.class));
            setMaterial = MethodHandles.filterArguments(material, 0, buffers.asType(
                    MethodType.methodType(extension, Object.class)));
        }

        void select(BlockState state, boolean water) {
            if (disabled) return;
            try {
                if (!(boolean)extendedFormat.invokeExact()) return;
                Object context = getContext.invokeExact();
                if (context != null) {
                    var material = water ? Blocks.WATER.defaultBlockState() : state;
                    setMaterial.invokeExact(context, material, (short)(water ? 1 : -1), (byte)state.getLightEmission());
                }
            } catch (Throwable unavailable) {
                if (unavailable instanceof Error error) throw error;
                disabled = true;
                LogUtils.getLogger().warn("Seawater filter shader material unavailable", unavailable);
            }
        }
    }
}
