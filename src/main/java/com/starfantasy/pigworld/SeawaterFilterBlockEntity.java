package com.starfantasy.pigworld;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

public final class SeawaterFilterBlockEntity extends BlockEntity {
    public static final DeferredRegister<BlockEntityType<?>> TYPES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, PigWorldMod.ID);
    private static final RegistryObject<BlockEntityType<SeawaterFilterBlockEntity>> TYPE = TYPES.register(
            "seawater_filter", () -> BlockEntityType.Builder.of(SeawaterFilterBlockEntity::new,
                    PigWorldContent.SEAWATER_FILTER.get()).build(null));

    private LazyOptional<IFluidHandler> outlet = LazyOptional.of(() -> Source.INSTANCE);

    public SeawaterFilterBlockEntity(BlockPos pos, BlockState state) {
        super(TYPE.get(), pos, state);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.FLUID_HANDLER && !isRemoved()) return outlet.cast();
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        outlet.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        outlet = LazyOptional.of(() -> Source.INSTANCE);
    }

    private enum Source implements IFluidHandler {
        INSTANCE;

        @Override public int getTanks() { return 1; }
        @Override public int getTankCapacity(int tank) { return tank == 0 ? Integer.MAX_VALUE : 0; }
        @Override public FluidStack getFluidInTank(int tank) { return drain(getTankCapacity(tank), FluidAction.SIMULATE); }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return tank == 0 && stack.getFluid() == Fluids.WATER && !stack.hasTag(); }
        @Override public int fill(FluidStack resource, FluidAction action) { return 0; }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return isFluidValid(0, resource) ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int requested, FluidAction action) {
            return requested > 0 ? new FluidStack(Fluids.WATER, requested) : FluidStack.EMPTY;
        }
    }
}
