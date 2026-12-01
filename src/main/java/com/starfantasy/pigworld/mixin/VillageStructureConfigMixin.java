package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.VillageConfigHooks;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChunkGeneratorStructureState.class)
public abstract class VillageStructureConfigMixin {
    @ModifyVariable(method="<init>", at=@At("HEAD"), argsOnly=true)
    private static List<Holder<StructureSet>> pigworld$configureStructures(List<Holder<StructureSet>> sets) {
        return VillageConfigHooks.structureSets(sets);
    }
}
