package com.starfantasy.pigworld.client;

import com.starfantasy.pigworld.*;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** One dimension-wide event, independent of entity tracking or distance. */
@Mod.EventBusSubscriber(modid=PigWorldMod.ID,value=Dist.CLIENT)
public final class CosmosDescentTitle {
    private static final ResourceLocation FONT=PigWorldMod.id("cosmos_title");
    private static CosmosNetwork.DescentTitle active;
    public static void receive(CosmosNetwork.DescentTitle packet){
        var level=Minecraft.getInstance().level;if(level!=null&&level.dimension().location().equals(packet.dimension()))active=packet;
    }
    public static void clear(UUID owner){if(active!=null&&active.owner().equals(owner))active=null;}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        if(event.phase!=TickEvent.Phase.END||active==null)return;var level=Minecraft.getInstance().level;
        if(level==null||!level.dimension().location().equals(active.dimension())||level.getGameTime()-active.start()>=62)active=null;
    }
    public static void render(ForgeGui gui,GuiGraphics graphics,float partial,int width,int height){
        var mc=Minecraft.getInstance();var packet=active;if(packet==null||mc.level==null||!mc.level.dimension().location().equals(packet.dimension()))return;
        float age=mc.level.getGameTime()-packet.start()+partial;
        float alpha=CosmosPig.smooth(0,3.2F,age)*(1-CosmosPig.smooth(50,62,age));if(age<0||alpha<.025F)return;
        var style=Style.EMPTY.withFont(FONT);var name=PigWorldEntities.COSMOS.get().getDescription().copy().withStyle(style);
        var font=mc.font;float mainScale=Math.min(width*.61F/Math.max(1,font.width(name)),height*.36F/9);
        mainScale*=1.035F-.035F*CosmosPig.smooth(0,3.2F,age);
        float subScale=Math.min(width*.019F,height*.045F)/9,gap=Math.min(width*.013F,height*.03F);
        float top=height*.47F-(mainScale*9+gap+subScale*9)/2;
        var pose=graphics.pose();pose.pushPose();pose.translate(width/2F,top,200);pose.scale(mainScale,mainScale,1);
        graphics.drawString(font,name,-font.width(name)/2,0,((int)(alpha*255)<<24)|0xFFFFFF,false);pose.popPose();
        float subAlpha=alpha*CosmosPig.smooth(1.6F,6,age);if(subAlpha<.025F)return;
        String subtitle=Component.translatable("gui.starfantasy_pigworld.cosmos_subtitle").getString();
        var letters=subtitle.codePoints().mapToObj(cp->Component.literal(new String(Character.toChars(cp))).withStyle(style)).toList();
        float tracking=2.25F,total=0;for(var letter:letters)total+=font.width(letter);total+=tracking*Math.max(0,letters.size()-1);
        pose.pushPose();pose.translate(width/2F,top+mainScale*9+gap,200);pose.scale(subScale,subScale,1);float x=-total/2;
        for(var letter:letters){pose.pushPose();pose.translate(x,0,0);graphics.drawString(font,letter,0,0,((int)(subAlpha*255)<<24)|0xFFFFFF,false);pose.popPose();x+=font.width(letter)+tracking;}pose.popPose();
    }
    private CosmosDescentTitle(){}
}
