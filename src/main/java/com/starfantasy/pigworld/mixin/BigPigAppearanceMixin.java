package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.BigPigAppearance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.world.entity.animal.Pig;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Pig.class)
public abstract class BigPigAppearanceMixin implements BigPigAppearance {
    @Unique private static final EntityDataAccessor<Boolean> pigworld$bigPig = SynchedEntityData.defineId(Pig.class, EntityDataSerializers.BOOLEAN);
    @Inject(method="defineSynchedData", at=@At("TAIL"))
    private void pigworld$define(CallbackInfo ci) { ((Pig)(Object)this).getEntityData().define(pigworld$bigPig, false); }
    public boolean pigworld$isBigPig() { return ((Pig)(Object)this).getEntityData().get(pigworld$bigPig); }
    public void pigworld$setBigPig(boolean value) { ((Pig)(Object)this).getEntityData().set(pigworld$bigPig, value); }
    @Inject(method="addAdditionalSaveData", at=@At("TAIL"))
    private void pigworld$save(CompoundTag tag, CallbackInfo ci) { tag.putBoolean("PigworldBigPig", pigworld$isBigPig()); }
    @Inject(method="readAdditionalSaveData", at=@At("TAIL"))
    private void pigworld$load(CompoundTag tag, CallbackInfo ci) { pigworld$setBigPig(tag.getBoolean("PigworldBigPig")); }
}
