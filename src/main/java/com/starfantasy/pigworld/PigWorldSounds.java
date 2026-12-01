package com.starfantasy.pigworld;

import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class PigWorldSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, PigWorldMod.ID);
    public static final RegistryObject<SoundEvent> BGM01 = register("music.bgm01");

    public static final RegistryObject<SoundEvent> GAME_TABLE_CLICK = register("game_table_click");
    public static final RegistryObject<SoundEvent> GAME_TABLE_HIT = register("game_table_hit");
    public static final RegistryObject<SoundEvent> GAME_TABLE_FAILED = register("game_table_failed");
    public static final RegistryObject<SoundEvent> GAME_TABLE_COMPLETE = register("game_table_complete");

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(PigWorldMod.id(name)));
    }

    private PigWorldSounds() {}
}
