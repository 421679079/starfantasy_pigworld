package com.starfantasy.pigworld.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.starfantasy.pigworld.*;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid=PigWorldMod.ID,value=Dist.CLIENT)
public final class FlyingPigControls {
    public static final KeyMapping DESCEND=new KeyMapping("key.starfantasy_pigworld.fly_descend",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_LEFT_CONTROL,PigWorldMod.WORLD.location().toLanguageKey("dimension"));
    static int previous=99,previousEntity=-1;
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;var mc=Minecraft.getInstance();
        if(mc.player==null||!(mc.player.getVehicle() instanceof FlyingPig pig)){previous=99;previousEntity=-1;return;}
        int vertical=mc.screen==null?((mc.options.keyJump.isDown()?1:0)-(DESCEND.isDown()?1:0)):0;
        pig.setFlightInput(vertical);
        if(previous!=vertical||previousEntity!=pig.getId()||mc.player.tickCount%5==0){
            FlightNetwork.CHANNEL.sendToServer(new FlightNetwork.Input(pig.getId(),vertical));previous=vertical;previousEntity=pig.getId();
        }
    }
    @Mod.EventBusSubscriber(modid=PigWorldMod.ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration{
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event){event.register(DESCEND);}
    }
}
