package com.starfantasy.pigworld.fluid;

import com.starfantasy.pigworld.PigWorldMod;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class FluidRepulsionBlocks {
    private static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,PigWorldMod.ID);
    public static final RegistryObject<FluidBarrierBlock> BARRIER=BLOCKS.register("fluid_barrier",FluidBarrierBlock::new);
    public static void register(IEventBus bus){BLOCKS.register(bus);}
    private FluidRepulsionBlocks(){}
}
