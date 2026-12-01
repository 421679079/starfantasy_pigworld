package com.starfantasy.pigworld.client;

import com.starfantasy.pigworld.PigWorldMod;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=PigWorldMod.ID, value=Dist.CLIENT)
public final class CaptainCompassTooltip {
    @SubscribeEvent public static void tooltip(ItemTooltipEvent event) {
        var stack=event.getItemStack();
        if (!stack.is(Items.COMPASS) || !stack.hasTag() || !stack.getTag().getBoolean("GreatPigNavigator")) return;
        var lines=event.getToolTip();
        String motto=Component.translatable("tooltip.starfantasy_pigworld.navigator_compass").getString();
        for (int i=0;i<lines.size();i++) {
            String text=lines.get(i).getString();
            if (i!=0 && !text.equals(motto)) continue;
            var animated=Component.empty();
            double light=(Util.getMillis()%2800)/2800.0*(text.length()+7)-3;
            for (int j=0;j<text.length();j++) {
                int shade=160+(int)(95*Math.max(0,1-Math.abs(light-j)/2.5));
                animated.append(Component.literal(text.substring(j,j+1)).withStyle(s -> s.withColor(shade*0x010101)));
            }
            lines.set(i,animated);
        }
    }
}
