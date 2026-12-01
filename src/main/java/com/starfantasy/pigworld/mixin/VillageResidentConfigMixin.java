package com.starfantasy.pigworld.mixin;

import com.starfantasy.pigworld.VillageConfigHooks;
import java.util.Optional;
import net.minecraft.core.HolderGetter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(StructureTemplateManager.class)
public abstract class VillageResidentConfigMixin {
    @Shadow @Final private HolderGetter<Block> blockLookup;

    @Inject(method="loadFromResource", at=@At("RETURN"), cancellable=true)
    private void pigworld$configureResidents(ResourceLocation id, CallbackInfoReturnable<Optional<StructureTemplate>> cir) {
        cir.setReturnValue(cir.getReturnValue().map(template -> VillageConfigHooks.residents(id, template, blockLookup)));
    }
}
