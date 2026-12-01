package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.GardenSceneryPlacement;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkGenerator.class)
public abstract class GardenSceneryStartMixin {
    @Inject(method = "createStructures", at = @At("TAIL"))
    private void pigworld$prioritizeGardenBuildings(RegistryAccess registries, ChunkGeneratorStructureState state,
            StructureManager manager, ChunkAccess chunk, StructureTemplateManager templates, CallbackInfo ci) {
        GardenSceneryPlacement.checkStart((ChunkGenerator)(Object)this, registries, state, manager, chunk, templates);
    }
}
