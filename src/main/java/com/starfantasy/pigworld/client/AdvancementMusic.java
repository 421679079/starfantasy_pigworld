package com.starfantasy.pigworld.client;

import com.starfantasy.pigworld.PigWorldSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.sounds.Music;

public final class AdvancementMusic {
    public static void play() {
        var manager = Minecraft.getInstance().getMusicManager();
        manager.stopPlaying();
        manager.startPlaying(new Music(Holder.direct(PigWorldSounds.BGM01.get()), 12000, 24000, false));
    }

    private AdvancementMusic() {}
}
