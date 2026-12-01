package com.starfantasy.pigworld.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.starfantasy.pigworld.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=PigWorldMod.ID,value=Dist.CLIENT)
public final class CosmosArrival {
    private static final ResourceLocation DARK=CosmosPigRenderer.asset("dark"),WHITE=CosmosPigRenderer.asset("white"),RING=CosmosPigRenderer.asset("arrival_ring");
    private static final int[] CUES={2,12,24,38,52,68,84,102,114,132,149,155,161,182,202,214,238,264,290,312,325,350,372,405};
    private static final float[] POWERS={.8F,.42F,.65F,.48F,.72F,.45F,.65F,.5F,.72F,.5F,1,.8F,.85F,.6F,.68F,.5F,.7F,.75F,.6F,.7F,.7F,.6F,.8F,.65F};
    private static final Map<UUID,View> VIEWS=new HashMap<>();
    private record Bolt(UUID owner,Vec3 ground,long started,List<List<Vec3>> paths){}
    private static final List<Bolt> BOLTS=new ArrayList<>();
    private static ResourceLocation dimension;
    private static float previousRain=-1,previousThunder=-1;
    private static final class View {
        CosmosNetwork.Snapshot state;final CosmosPig proxy;final CosmosMotion motion=new CosmosMotion();long received;float lastSound;
        final List<List<Vec3>>[] strokes;
        @SuppressWarnings("unchecked") View(CosmosNetwork.Snapshot state){
            this.state=state;var level=Minecraft.getInstance().level;lastSound=state.age();accept(state);
            proxy=PigWorldEntities.COSMOS.get().create(level);proxy.setUUID(state.uuid());
            strokes=new List[CUES.length];
            for(int i=0;i<CUES.length;i++)strokes[i]=lightning(state.uuid().getLeastSignificantBits()+i*19937L,POWERS[i]>=.65F,i);
        }
        void accept(CosmosNetwork.Snapshot snapshot){
            state=snapshot;received=System.nanoTime();var p=snapshot.position();
            motion.offer(snapshot.sampleTick(),p.x,p.y,p.z,snapshot.yaw(),snapshot.pitch(),snapshot.age(),received);
        }
    }
    public static void receive(CosmosNetwork.Snapshot state){
        var level=Minecraft.getInstance().level;if(level==null||!level.dimension().location().equals(state.dimension()))return;
        if(!state.dimension().equals(dimension)){VIEWS.clear();BOLTS.clear();dimension=state.dimension();previousRain=previousThunder=-1;}
        if(state.removed()){VIEWS.remove(state.uuid());BOLTS.removeIf(b->b.owner.equals(state.uuid()));CosmosDescentTitle.clear(state.uuid());return;}
        var old=VIEWS.get(state.uuid());if(old==null||old.state.start()!=state.start())VIEWS.put(state.uuid(),new View(state));
        else old.accept(state);
    }
    public static void lightning(CosmosNetwork.Lightning packet){
        var mc=Minecraft.getInstance();if(mc.level==null||!mc.level.dimension().location().equals(packet.dimension()))return;
        if(!packet.dimension().equals(dimension)){VIEWS.clear();BOLTS.clear();dimension=packet.dimension();previousRain=previousThunder=-1;}
        mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.LIGHTNING_BOLT_THUNDER,.9F,.7F));
        mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.LIGHTNING_BOLT_IMPACT,.3F,.8F));
        BOLTS.add(new Bolt(packet.owner(),packet.ground(),System.nanoTime(),lightning(packet.seed(),true,0,false)));
    }
    public static boolean hasView(UUID uuid){return VIEWS.containsKey(uuid);}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;var mc=Minecraft.getInstance();
        if(mc.level==null){VIEWS.clear();BOLTS.clear();dimension=null;previousRain=previousThunder=-1;return;}
        if(!mc.level.dimension().location().equals(dimension)){VIEWS.clear();BOLTS.clear();dimension=mc.level.dimension().location();previousRain=previousThunder=-1;return;}
        long now=System.nanoTime();BOLTS.removeIf(b->now-b.started>=800_000_000L);
        float localStorm=-1;
        var it=VIEWS.values().iterator();while(it.hasNext()){
            var view=it.next();if(now-view.received>5_000_000_000L){it.remove();continue;}
            float age=view.motion.sample(now).age();
            if(age>=0)localStorm=Math.max(localStorm,CosmosPig.smooth(0,80,age));
            for(int i=0;i<CUES.length;i++)if(view.lastSound<CUES[i]&&age>=CUES[i]){
                mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.LIGHTNING_BOLT_THUNDER,.25F+POWERS[i]*.7F,.65F));
                if(POWERS[i]>=.7F)mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(SoundEvents.LIGHTNING_BOLT_IMPACT,.35F,.7F));
            }
            view.lastSound=age;
        }
        // Dimensions can share weather data, so the storm override is local to the viewer.
        if(localStorm>=0){
            if(previousRain<0){previousRain=mc.level.getRainLevel(1);previousThunder=mc.level.getThunderLevel(1);}
            mc.level.setRainLevel(Math.max(previousRain,localStorm));mc.level.setThunderLevel(Math.max(previousThunder,localStorm));
        }else if(previousRain>=0){mc.level.setRainLevel(previousRain);mc.level.setThunderLevel(previousThunder);previousRain=previousThunder=-1;}
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;var mc=Minecraft.getInstance();if(mc.level==null||VIEWS.isEmpty()&&BOLTS.isEmpty())return;
        var camera=mc.gameRenderer.getMainCamera().getPosition();var buffers=mc.renderBuffers().bufferSource();var pose=e.getPoseStack();
        float oldStart=RenderSystem.getShaderFogStart(),oldEnd=RenderSystem.getShaderFogEnd();
        try{
            // Flush inside this scope so the extended fog range applies to these passes only.
            RenderSystem.setShaderFogStart(768);RenderSystem.setShaderFogEnd(1024);
            for(var view:VIEWS.values()){
                var s=view.state;var visual=view.motion.sample(System.nanoTime());float age=visual.age();
                if(camera.distanceToSqr(s.position())>CosmosNetwork.RANGE*CosmosNetwork.RANGE)continue;
                Vec3 location=new Vec3(visual.x(),visual.y(),visual.z());view.proxy.visualAge(age);
                view.proxy.applyRenderSnapshot(s.start(),s.anchor(),location,visual.yaw(),visual.pitch(),s.walking());
                pose.pushPose();pose.translate(location.x-camera.x,location.y-camera.y,location.z-camera.z);
                mc.getEntityRenderDispatcher().getRenderer(view.proxy).render(view.proxy,view.proxy.getYRot(),e.getPartialTick(),pose,buffers,LightTexture.FULL_BRIGHT);pose.popPose();
                Vec3 center=location.add(0,CosmosPig.SCALE*.46,0);
                CosmosInteriorBlackHole.render(pose,buffers,camera,center,age);
                if(age>=CosmosPig.INTRO_TICKS&&!CosmosInteriorBlackHole.visible(camera,center))
                    CosmosTractorBeam.render(e,mc,buffers,center,s.beamRadius());
                if(age<0||age>=CosmosPig.INTRO_TICKS)continue;
                pose.pushPose();pose.translate(s.anchor().x-camera.x,s.anchor().y-camera.y,s.anchor().z-camera.z);
                effects(pose,buffers,view,age);pose.popPose();
            }
            for(var bolt:BOLTS){
                if(camera.distanceToSqr(bolt.ground)>CosmosNetwork.RANGE*CosmosNetwork.RANGE)continue;
                float age=(System.nanoTime()-bolt.started)/50_000_000F;
                float strength=age<0||age>=15?0:(float)Math.exp(-age*.22)*(.65F+.35F*(float)Math.pow(Math.cos(age*.9),2));
                if(strength<.04)continue;
                pose.pushPose();pose.translate(bolt.ground.x-camera.x,bolt.ground.y-camera.y,bolt.ground.z-camera.z);pose.scale(CosmosPig.LIGHTNING_SCALE,CosmosPig.LIGHTNING_SCALE,CosmosPig.LIGHTNING_SCALE);
                for(int i=0;i<bolt.paths.size();i++){
                    float width=i==0?1.1F:.5F;
                    ribbon(pose,buffers.getBuffer(RenderType.eyes(WHITE)),bolt.paths.get(i),width,strength,strength,strength);
                    ribbon(pose,buffers.getBuffer(RenderType.eyes(WHITE)),bolt.paths.get(i),width*3.7F,strength*.04F,strength*.09F,strength*.2F);
                }
                pose.popPose();
            }
            buffers.endBatch();
        }finally{RenderSystem.setShaderFogStart(oldStart);RenderSystem.setShaderFogEnd(oldEnd);}
    }
    private static void effects(PoseStack pose,MultiBufferSource buffers,View view,float age){
        float seconds=age/20,open=(.3F+.7F*CosmosPig.smooth(0,35,age))*(1-CosmosPig.smooth(370,430,age));
        pose.pushPose();pose.scale(CosmosPig.LIGHTNING_SCALE,CosmosPig.LIGHTNING_SCALE,CosmosPig.LIGHTNING_SCALE);
        for(int i=0;i<CUES.length;i++){
            float dt=(age-CUES[i])/20,envelope=dt>=0&&dt<.75F?(dt<.11F?1-dt*1.8F:(float)(Math.exp(-(dt-.11)*6)*(.4+.6*Math.pow(Math.cos(dt*29),2)))):0;
            if(envelope<.06)continue;
            boolean main=POWERS[i]>=.65F;
            for(var path:view.strokes[i]){
                float width=main?1.1F:.32F;if(path!=view.strokes[i].get(0))width*=.45F;
                ribbon(pose,buffers.getBuffer(RenderType.eyes(WHITE)),path,width,envelope,envelope,envelope);
                ribbon(pose,buffers.getBuffer(RenderType.eyes(WHITE)),path,width*3.7F,envelope*.04F,envelope*.09F,envelope*.2F);
            }
        }
        pose.popPose();
        if(open>.001){
            pose.pushPose();pose.translate(0,73*CosmosPig.ARRIVAL_SCALE,0);pose.scale(open*CosmosPig.ARRIVAL_SCALE,open*CosmosPig.ARRIVAL_SCALE,open*CosmosPig.ARRIVAL_SCALE);
            var black=buffers.getBuffer(RenderType.entityCutoutNoCull(DARK));
            for(int i=0;i<96;i++){
                double a=i*Math.PI*2/96,b=(i+1)*Math.PI*2/96;
                vertex(pose,black,0,0,0,.5F,.5F,0,0,0,1);vertex(pose,black,(float)Math.cos(a)*18,0,(float)Math.sin(a)*18,0,0,0,0,0,1);
                vertex(pose,black,(float)Math.cos(b)*18,0,(float)Math.sin(b)*18,1,1,0,0,0,1);vertex(pose,black,0,0,0,.5F,.5F,0,0,0,1);
            }
            pose.translate(0,-.06,0);pose.mulPose(Axis.YP.rotation(seconds*.13F));CosmosPigRenderer.quad(pose,buffers.getBuffer(RenderType.entityTranslucent(RING)),29.5F,true);pose.popPose();
        }
    }
    private static List<List<Vec3>> lightning(long seed,boolean main,int index){return lightning(seed,main,index,true);}
    private static List<List<Vec3>> lightning(long seed,boolean main,int index,boolean space){
        var random=new Random(seed);var paths=new ArrayList<List<Vec3>>();double x=main?0:(index%2==0?-1:1)*(12+random.nextDouble()*14),z=main?0:-10-random.nextDouble()*22;
        if(space){x*=CosmosPig.LIGHTNING_SPACING;z*=CosmosPig.LIGHTNING_SPACING;}
        var trunk=new ArrayList<Vec3>();for(int i=0;i<=24;i++)trunk.add(new Vec3(x+(i==0||i==24?0:(random.nextDouble()-.5)*(main?4.5:7)),Mth.lerp(i/24D,main?160:110,.1),z+(i==24?0:(random.nextDouble()-.5)*3)));paths.add(trunk);
        for(int n=0;n<(main?6:3);n++){var start=trunk.get(6+random.nextInt(13));var branch=new ArrayList<Vec3>();branch.add(start);for(int i=1;i<7;i++)branch.add(start.add((random.nextDouble()-.5)*3+i*(n%2==0?-1.6:1.6),-i*(2+random.nextDouble()*1.5),i*(random.nextDouble()-.5)*2));paths.add(branch);}return paths;
    }
    private static void ribbon(PoseStack pose,VertexConsumer out,List<Vec3> points,float width,float red,float green,float blue){
        for(int i=0;i<points.size()-1;i++){
            Vec3 a=points.get(i),b=points.get(i+1),side=b.subtract(a).cross(new Vec3(0,0,1)).normalize().scale(width);
            Vec3[] p={a.add(side),a.subtract(side),b.subtract(side),b.add(side)};
            ribbonFace(pose,out,p,red,green,blue);
            Vec3[] second={new Vec3(a.x,a.y,a.z+width),new Vec3(a.x,a.y,a.z-width),new Vec3(b.x,b.y,b.z-width),new Vec3(b.x,b.y,b.z+width)};
            ribbonFace(pose,out,second,red,green,blue);
        }
    }
    private static void ribbonFace(PoseStack pose,VertexConsumer out,Vec3[] points,float red,float green,float blue){
        // Both windings are needed because the eyes render pass culls back faces.
        for(int side=0;side<2;side++)for(int j=0;j<4;j++){
            var point=points[side==0?j:3-j];
            vertex(pose,out,(float)point.x,(float)point.y,(float)point.z,0,0,red,green,blue,1);
        }
    }
    private static void vertex(PoseStack pose,VertexConsumer out,float x,float y,float z,float u,float v,float r,float g,float b,float alpha){CosmosPigRenderer.vertex(pose,out,x,y,z,u,v,r,g,b,alpha);}
    private CosmosArrival(){}
}
