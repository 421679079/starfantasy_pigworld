package com.starfantasy.pigworld;

import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraftforge.registries.DeferredRegister;

/** A garden above sea level around the fixed return spring, tapering into natural relief. */
public enum StarSpringShelf implements DensityFunction.SimpleFunction {
    INSTANCE;

    private static final double GARDEN_RADIUS = 64.0;
    private static final double OUTER_RADIUS = 224.0;
    // The garden starts at -0.02. This floor also puts the terrain above sea level.
    private static final double GARDEN_FLOOR = 0.08;
    private static final double OUTER_FLOOR = -0.9;

    public static final DeferredRegister<Codec<? extends DensityFunction>> TYPES =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, PigWorldMod.ID);
    private static final KeyDispatchDataCodec<StarSpringShelf> CODEC = KeyDispatchDataCodec.of(Codec.unit(INSTANCE));
    static {
        TYPES.register("spring_shelf", CODEC::codec);
    }

    @Override public double compute(FunctionContext pos) {
        double distance = Math.hypot(pos.blockX(), pos.blockZ());
        if (distance <= GARDEN_RADIUS) return GARDEN_FLOOR;
        if (distance >= OUTER_RADIUS) return OUTER_FLOOR;
        double t = (distance - GARDEN_RADIUS) / (OUTER_RADIUS - GARDEN_RADIUS);
        return GARDEN_FLOOR + (OUTER_FLOOR - GARDEN_FLOOR) * t * t * (3.0 - 2.0 * t);
    }

    @Override public double minValue() { return OUTER_FLOOR; }
    @Override public double maxValue() { return GARDEN_FLOOR; }
    @Override public KeyDispatchDataCodec<StarSpringShelf> codec() { return CODEC; }
}

