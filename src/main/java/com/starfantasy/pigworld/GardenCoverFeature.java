package com.starfantasy.pigworld;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/** Continuous patches across chunk borders, with different planting rules for meadows, shallow water and offshore reefs. */
public final class GardenCoverFeature extends Feature<NoneFeatureConfiguration> {
    private static final SimplexNoise PATCH = new SimplexNoise(RandomSource.create(7318051));
    private static final ResourceKey<Biome> DEEP_OCEAN =
            ResourceKey.create(Registries.BIOME, PigWorldMod.id("far_dream_ocean"));
    private static final Block[] CORALS = {Blocks.TUBE_CORAL, Blocks.BRAIN_CORAL, Blocks.BUBBLE_CORAL, Blocks.FIRE_CORAL, Blocks.HORN_CORAL};
    private static final Block[] FANS = {Blocks.TUBE_CORAL_FAN, Blocks.BRAIN_CORAL_FAN, Blocks.BUBBLE_CORAL_FAN, Blocks.FIRE_CORAL_FAN, Blocks.HORN_CORAL_FAN};

    public GardenCoverFeature() { super(NoneFeatureConfiguration.CODEC); }

    private static BlockState gardenDecoration(RandomSource random) {
        int choice = random.nextInt(100);
        if (choice < 20) return PigWorldContent.CREAM_BLOSSOM.get().defaultBlockState();
        if (choice < 40) return PigWorldContent.LAVENDER_STARS.get().defaultBlockState();
        if (choice < 55) return PigWorldContent.CREAM_BELLS.get().defaultBlockState();
        if (choice < 65) return PigWorldContent.BLUSH_SPIKE.get().defaultBlockState();
        if (choice < 90) return PigWorldContent.CREAM_FERN.get().defaultBlockState();
        return PigWorldContent.PEACH_MUSHROOMS.get().defaultBlockState();
    }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var world = context.level();
        var random = context.random();
        int x0 = context.origin().getX(), z0 = context.origin().getZ();
        for (int dx = 0; dx < 16; dx++) for (int dz = 0; dz < 16; dz++) {
            int x = x0 + dx, z = z0 + dz;
            double patch = PATCH.getValue(x * .047, z * .047);
            int y = world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (world.getBlockState(pos.below()).is(PigWorldContent.BLUSH_TURF.get()) && world.isEmptyBlock(pos)) {
                if (random.nextDouble() > .42 + patch * .16) continue;
                float choice = random.nextFloat();
                BlockState plant;
                if (choice < .47) plant = PigWorldContent.BLUSH_GRASS.get().defaultBlockState();
                else if (choice < .53) {
                    if (patch > -.25 && world.isEmptyBlock(pos.above())) {
                        DoublePlantBlock.placeAt(world, PigWorldContent.TALL_BLUSH_GRASS.get().defaultBlockState(), pos, 2);
                        continue;
                    }
                    plant = PigWorldContent.BLUSH_GRASS.get().defaultBlockState();
                } else if (choice < .69) plant = gardenDecoration(random);
                else if (choice < .75) plant = PigWorldContent.ROSE_BELL.get().defaultBlockState();
                else plant = Blocks.PINK_PETALS.defaultBlockState()
                    .setValue(PinkPetalsBlock.AMOUNT, 1 + random.nextInt(4))
                    .setValue(PinkPetalsBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random));
                if (plant.canSurvive(world, pos)) world.setBlock(pos, plant, 2);
            }

            // The dimension's noise settings set sea level to 64.
            BlockPos surface = new BlockPos(x, 64, z);
            int floor = world.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
            int depth = 64 - floor;
            if (depth < 1 || !world.getFluidState(surface.below()).is(FluidTags.WATER)) continue;
            if (depth <= 4 && patch > .04 && random.nextFloat() < .23 && world.isEmptyBlock(surface)) {
                BlockState lily = (random.nextFloat() < .32 ? PigWorldContent.FLOWERING_LILY : PigWorldContent.BLUSH_LILY).get().defaultBlockState();
                if (lily.canSurvive(world, surface)) world.setBlock(surface, lily, 2);
            }
            BlockPos bottom = new BlockPos(x, floor, z);
            if (depth > 20 && !world.getBiome(bottom).is(DEEP_OCEAN)) continue;
            if (depth < 2 || !world.getBlockState(bottom).is(Blocks.WATER)) continue;
            float choice = random.nextFloat();
            BlockState plant = null;
            if (patch > -.15 && choice < .12) {
                int color = random.nextInt(CORALS.length);
                plant = (choice < .05 ? FANS[color] : CORALS[color]).defaultBlockState();
            } else if (choice > .86) plant = Blocks.SEAGRASS.defaultBlockState();
            else if (choice > .845 && patch > .25) plant = Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 1 + random.nextInt(3));
            if (plant != null && plant.canSurvive(world, bottom)) world.setBlock(bottom, plant, 2);
        }
        return true;
    }
}
