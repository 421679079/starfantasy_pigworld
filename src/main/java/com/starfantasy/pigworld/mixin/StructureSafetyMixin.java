package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.*;
import java.util.function.Predicate;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Validate the completed plan before any blocks are placed, without loading neighbouring chunks. */
@Mixin(Structure.class)
public abstract class StructureSafetyMixin {
    @Inject(method="generate",at=@At("RETURN"),cancellable=true)
    private void pigworld$boundPlan(RegistryAccess registries,ChunkGenerator generator,BiomeSource biomes,
            RandomState random,StructureTemplateManager templates,long seed,ChunkPos chunk,int references,
            LevelHeightAccessor height,Predicate<Holder<Biome>> allowed,CallbackInfoReturnable<StructureStart> cir){
        var start=cir.getReturnValue();
        if(!start.isValid())return;
        var id=registries.registryOrThrow(Registries.STRUCTURE).getKey((Structure)(Object)this);
        if(id!=null&&id.getNamespace().equals(PigWorldMod.ID)&&!SharedStructurePlacement.safeBounds(chunk,start.getBoundingBox()))
            cir.setReturnValue(StructureStart.INVALID_START);
    }
}
