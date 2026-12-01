package com.starfantasy.pigworld;

import net.minecraft.core.particles.*;
import net.minecraftforge.registries.*;

public final class PigWorldParticles {
    public static final DeferredRegister<ParticleType<?>> TYPES=DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES,PigWorldMod.ID);
    public static final RegistryObject<SimpleParticleType> SPRING_MOTE=TYPES.register("spring_mote",()->new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> APOCALYPTIUM_FLAME=TYPES.register("apocalyptium_flame",()->new SimpleParticleType(false));
}
