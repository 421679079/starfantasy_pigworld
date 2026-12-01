package com.starfantasy.pigworld;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.*;

/** Anchors the spring's block entity renderer. */
public final class StarSpringBlockEntity extends BlockEntity {
    public static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,PigWorldMod.ID);
    public static final RegistryObject<BlockEntityType<StarSpringBlockEntity>> TYPE=TYPES.register("star_spring_portal",
            ()->BlockEntityType.Builder.of(StarSpringBlockEntity::new,PigWorldContent.STAR_SPRING_PORTAL.get()).build(null));
    public StarSpringBlockEntity(BlockPos pos,BlockState state){super(TYPE.get(),pos,state);}
}
