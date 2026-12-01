package com.starfantasy.pigworld.enchantment;

import com.starfantasy.pigworld.PigWorldMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class PigWorldEnchantments {
    public static final ResourceLocation UNBREAKABLE_ID = PigWorldMod.id("unbreakable");
    public static final DeferredRegister<Enchantment> REGISTER =
            DeferredRegister.create(ForgeRegistries.ENCHANTMENTS, PigWorldMod.ID);
    public static final RegistryObject<Enchantment> UNBREAKABLE =
            REGISTER.register(UNBREAKABLE_ID.getPath(), UnbreakableEnchantment::new);

    private PigWorldEnchantments() {}
}
