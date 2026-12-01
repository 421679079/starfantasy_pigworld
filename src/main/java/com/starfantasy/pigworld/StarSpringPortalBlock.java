package com.starfantasy.pigworld;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Dream spring surface: client visuals, deferred server-side return on contact. */
public final class StarSpringPortalBlock extends Block implements EntityBlock {
    private static final VoxelShape SURFACE = Block.box(0, 13, 0, 16, 14, 16);

    public StarSpringPortalBlock() {
        super(BlockBehaviour.Properties.copy(Blocks.GLASS).strength(0.3F).noCollission().noOcclusion()
                .lightLevel(state -> 11).sound(SoundType.AMETHYST));
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StarSpringBlockEntity(pos,state);
    }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }

    @Override public void entityInside(BlockState state,Level level,BlockPos pos,net.minecraft.world.entity.Entity entity) {
        StarSpringTravel.contact(level,pos,entity);
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SURFACE;
    }

    @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) != 0 || !level.isEmptyBlock(pos.above())) return;
        double x = pos.getX() + random.nextDouble(), z = pos.getZ() + random.nextDouble();
        level.addParticle(PigWorldParticles.SPRING_MOTE.get(), x, pos.getY() + 0.9, z, 0, 0, 0);
    }
}
