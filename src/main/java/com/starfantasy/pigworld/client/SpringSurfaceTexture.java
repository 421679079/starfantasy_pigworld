package com.starfantasy.pigworld.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.starfantasy.pigworld.PigWorldMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** One shared small texture pair, updated at 10 Hz only while a spring is rendered. */
final class SpringSurfaceTexture {
    static final ResourceLocation WATER=PigWorldMod.id("textures/environment/spring_cloud.png");
    static final ResourceLocation STARS=PigWorldMod.id("textures/environment/spring_stars.png");
    private static DynamicTexture water,stars;
    private static long lastFrame=Long.MIN_VALUE;
    private static final double[] SIN=new double[4096];
    static {for(int i=0;i<SIN.length;i++)SIN[i]=Math.sin(i*Math.PI*2/SIN.length);}
    private static double sin(double v){return SIN[((int)(v*(4096/(Math.PI*2))))&4095];}
    private static int rgba(int r,int g,int b,int a){return a<<24|Math.min(255,b)<<16|Math.min(255,g)<<8|Math.min(255,r);}
    static void update(long ticks){
        long frame=ticks/2;if(frame==lastFrame&&water!=null&&water.getPixels()!=null)return;
        var manager=Minecraft.getInstance().getTextureManager();
        if(water==null||water.getPixels()==null){
            water=new DynamicTexture(new NativeImage(256,256,false));stars=new DynamicTexture(new NativeImage(128,128,false));
            manager.register(WATER,water);manager.register(STARS,stars);
        }
        double t=(ticks%1_200_000)/20.0;
        NativeImage image=water.getPixels(),sparkles=stars.getPixels();
        for(int y=0;y<256;y++)for(int x=0;x<256;x++){
            double u=x*Math.PI*2/256,v=y*Math.PI*2/256;
            double swell=sin(u*2+sin(v+t*.25)+t*.3);
            double crossing=sin(v*3+sin(u*2-t*.35)-t*.6);
            double ripple=1-Math.abs(sin(u*4+v*2+crossing*.8+t*.85));
            ripple*=ripple;ripple*=ripple;ripple*=ripple;
            double caustic=1-Math.abs(sin(u*3-v*4+swell-t*.65));
            caustic*=caustic;caustic*=caustic;caustic*=caustic;
            double wave=(swell+crossing+2)/4, shine=(ripple+caustic)*.5;
            image.setPixelRGBA(x,y,rgba((int)(73+50*wave+35*shine),(int)(56+46*wave+50*shine),(int)(139+52*wave+37*shine),255));
        }
        for(int y=0;y<128;y++)for(int x=0;x<128;x++)sparkles.setPixelRGBA(x,y,0);
        for(int i=0;i<100;i++){
            int x=(i*47+i*i*13+17)&127,y=(i*73+i*i*7+31)&127;
            double pulse=(sin(t*(.7+(i%5)*.13)+i*2.399)+1)/2;
            double brightness=.12+.88*pulse*pulse;
            int c=rgba((int)(238*brightness),(int)(223*brightness),(int)(255*brightness),255);
            sparkles.setPixelRGBA(x,y,c);
            if(i%9==0&&pulse>.5)for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}})
                sparkles.setPixelRGBA((x+d[0])&127,(y+d[1])&127,rgba((int)(175*brightness),(int)(168*brightness),(int)(195*brightness),255));
        }
        water.upload();stars.upload();lastFrame=frame;
    }
}
