package com.starfantasy.pigworld.client;

import com.google.gson.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starfantasy.pigworld.PigAnimationAccess;
import com.starfantasy.pigworld.PigMineral;
import com.starfantasy.pigworld.PigWorldMod;
import com.starfantasy.pigworld.FlyingPig;
import com.starfantasy.pigworld.PigVillager;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.world.entity.animal.Pig;
import org.joml.Quaternionf;

public final class CreamPigModel extends EntityModel<Pig> {
    private final Map<String, JsonObject> elements = new HashMap<>(), groups = new HashMap<>(), clips = new HashMap<>();
    private final JsonArray roots;
    private final float textureWidth, textureHeight;
    private JsonObject clip;
    private float time;
    private String activeClip = "idle";
    private final int kind;
    private float colorAge;
    private int colorSeed;
    private boolean happyFace;
    private boolean nitwitEyes;
    private String accessory="none";
    private int cosmosPass;
    private org.joml.Matrix4f cosmosClipRoot;private float cosmosClipY;
    public void cosmosPass(int pass){cosmosPass=pass;}
    public void cosmosClip(org.joml.Matrix4f inverseRoot,float height){cosmosClipRoot=inverseRoot;cosmosClipY=height;}
    private static final float[] GLINT=new float[512];
    static {
        // Precomputing the glint curve avoids exp/pow in the vertex loop.
        for(int i=0;i<GLINT.length;i++){
            double phase=(double)i/GLINT.length,distance=Math.min(phase,1-phase)/.11;
            GLINT[i]=(float)Math.exp(-distance*distance);
        }
    }
    private static boolean flowing(int kind){return kind==1||kind==6||kind==7||kind==11;}

    public CreamPigModel() {
        this(0);
    }
    public CreamPigModel(int kind) {
        this.kind=kind;
        String modelName = switch (kind) {
            case 3 -> "qunyou_flying";
            case 10 -> "qunyou_villager";
            case 11 -> "qunyou_block";
            case 13 -> "cosmos_pig";
            default -> PigMineral.forRender(kind) != null ? "qunyou_block" : "qunyou";
        };
        try (var reader = new InputStreamReader(Minecraft.getInstance().getResourceManager()
                .open(PigWorldMod.id("pig_models/" + modelName + ".json")), StandardCharsets.UTF_8)) {
            var data = JsonParser.parseReader(reader).getAsJsonObject();
            data.getAsJsonArray("elements").forEach(e -> elements.put(e.getAsJsonObject().get("uuid").getAsString(), e.getAsJsonObject()));
            data.getAsJsonArray("groups").forEach(e -> groups.put(e.getAsJsonObject().get("uuid").getAsString(), e.getAsJsonObject()));
            data.getAsJsonArray("animations").forEach(e -> { var a=e.getAsJsonObject(); String name=a.get("name").getAsString();clips.put(name.substring(name.lastIndexOf('.')+1),a); });
            roots = data.getAsJsonArray("outliner");
            textureWidth = data.getAsJsonObject("resolution").get("width").getAsFloat();
            textureHeight = data.getAsJsonObject("resolution").get("height").getAsFloat();
            // Same base rig and clips; only the skin's face UVs differ. Coordinates
            // use the base 128-unit atlas, including for the finer 256px zombie skin.
            if(kind==12)try(var skinReader=new InputStreamReader(Minecraft.getInstance().getResourceManager()
                    .open(PigWorldMod.id("pig_models/zombie_pig_uv.json")),StandardCharsets.UTF_8)){
                var skin=JsonParser.parseReader(skinReader).getAsJsonObject();
                for(var cube:elements.values())if(skin.has(cube.get("name").getAsString())){
                    for(var face:skin.getAsJsonObject(cube.get("name").getAsString()).entrySet())
                        cube.getAsJsonObject("faces").getAsJsonObject(face.getKey()).add("uv",face.getValue());
                }
            }
        } catch (Exception error) { throw new IllegalStateException("Cannot load cream pig model", error); }
    }

    public static float babyScale(Pig pig) { return pig.isBaby() ? .5F : 1F; }
    public String activeClip() { return activeClip; }
    public float clipTime() { return time; }
    public int cubeCount() { return elements.size(); }

    @Override public void setupAnim(Pig pig, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        colorAge=age;colorSeed=pig.getId();happyFace=pig instanceof FlyingPig flying&&flying.isHappy()&&!pig.isDeadOrDying();
        accessory=pig instanceof PigVillager v&&!v.isBaby()?v.profession().accessory:"none";
        nitwitEyes=pig instanceof PigVillager v&&v.profession()==com.starfantasy.pigworld.VillagerProfession.NITWIT&&!pig.isDeadOrDying();
        float partial = age - pig.tickCount;
        int feedStart = ((PigAnimationAccess)pig).pigworld$feedStart();
        float feedTime = feedStart == Integer.MIN_VALUE ? -1 : (age-feedStart)/20F;
        if (pig.isDeadOrDying()) { activeClip="death"; time=(pig.deathTime+partial)/20F; }
        else if(pig instanceof PigVillager&&pig.isSleeping()){activeClip="sleep";time=age/20F;}
        else if(pig instanceof PigVillager citizen&&citizen.working()==4){activeClip="idle";time=age/20F;}
        else if(pig instanceof com.starfantasy.pigworld.CosmosPig cosmos){
            activeClip=cosmos.pursuing()?"walk":"idle";
            time=age/20F*(cosmos.pursuing()?com.starfantasy.pigworld.CosmosPig.WALK_ANIMATION_SPEED:1);
        }
        else if(pig instanceof FlyingPig flying){
            activeClip=flying.flyingPose()?(happyFace?"happy_fly":"fly"):limbSwingAmount>.015F?"walk":"idle";
            time=age/20F;
        }
        else if (feedTime >= 0 && feedTime < 3.6F) { activeClip="feed"; time=feedTime; }
        else if (limbSwingAmount > .015F) { activeClip="walk"; time=limbSwing * .8F / ((float)Math.PI*2); }
        else { activeClip="idle"; time=age/20F; }
        clip=clips.get(activeClip);
        if(kind==13&&pig instanceof com.starfantasy.pigworld.CosmosPig cosmos&&cosmos.introducing())time=0;
        float length=clip.get("length").getAsFloat();
        time=clip.get("loop").getAsString().equals("loop") ? time%length : Math.min(time,length);
    }

    private static float[] vec(JsonArray array) {
        return new float[]{array.get(0).getAsFloat(),array.get(1).getAsFloat(),array.get(2).getAsFloat()};
    }
    private static float[] point(JsonObject key) {
        var p=key.getAsJsonArray("data_points").get(0).getAsJsonObject();
        return new float[]{p.get("x").getAsFloat(),p.get("y").getAsFloat(),p.get("z").getAsFloat()};
    }
    private float[] sample(JsonObject animator, String channel) {
        if (animator == null || !animator.has("keyframes")) return new float[3];
        List<JsonObject> keys=new ArrayList<>();
        for (var value:animator.getAsJsonArray("keyframes")) {
            var k=value.getAsJsonObject();
            if (k.has("channel") && k.get("channel").getAsString().equals(channel)) keys.add(k);
        }
        if(keys.isEmpty())return new float[3];
        keys.sort(Comparator.comparingDouble(k->k.get("time").getAsDouble()));
        if(time<=keys.get(0).get("time").getAsFloat())return point(keys.get(0));
        for(int i=0;i<keys.size()-1;i++) {
            var a=keys.get(i); var b=keys.get(i+1);
            float ta=a.get("time").getAsFloat(),tb=b.get("time").getAsFloat();
            if(time>=tb)continue;
            float[] p1=point(a),p2=point(b); float u=(time-ta)/(tb-ta);
            String interpolation=a.get("interpolation").getAsString();
            if(interpolation.equals("step"))return p1;
            float[] out=new float[3];
            if(interpolation.equals("catmullrom")) {
                float[] p0=point(keys.get(Math.max(0,i-1))),p3=point(keys.get(Math.min(keys.size()-1,i+2)));
                for(int j=0;j<3;j++)out[j]=.5F*(2*p1[j]+(-p0[j]+p2[j])*u+(2*p0[j]-5*p1[j]+4*p2[j]-p3[j])*u*u+(-p0[j]+3*p1[j]-3*p2[j]+p3[j])*u*u*u);
            } else for(int j=0;j<3;j++)out[j]=p1[j]*(1-u)+p2[j]*u;
            return out;
        }
        return point(keys.get(keys.size()-1));
    }
    private static void rotate(PoseStack pose, float[] degrees) {
        pose.mulPose(new Quaternionf().rotationZYX((float)Math.toRadians(degrees[2]),(float)Math.toRadians(degrees[1]),(float)Math.toRadians(degrees[0])));
    }
    private static void move(PoseStack pose,float[] v,float sign) { pose.translate(v[0]*sign/16,v[1]*sign/16,v[2]*sign/16); }

    @Override public void renderToBuffer(PoseStack pose, VertexConsumer vertices, int light, int overlay, float red, float green, float blue, float alpha) {
        if(flowing(kind)||kind==9||kind==13)light=net.minecraft.client.renderer.LightTexture.FULL_BRIGHT;
        pose.pushPose();
        // Undo the conventional model's 24-unit downward origin; authored coordinates point up.
        pose.translate(0,1.5,0); pose.scale(1,-1,1);
        renderNodes(roots,pose,vertices,light,overlay,red,green,blue,alpha);
        pose.popPose();
    }
    private void renderNodes(JsonArray nodes,PoseStack pose,VertexConsumer vertices,int light,int overlay,float r,float g,float b,float alpha) {
        for(var node:nodes) {
            if(node.isJsonPrimitive()) { renderCube(elements.get(node.getAsString()),pose,vertices,light,overlay,r,g,b,alpha); continue; }
            var branch=node.getAsJsonObject(); String id=branch.get("uuid").getAsString(); var group=groups.get(id);
            var tracks=clip.getAsJsonObject("animators"); JsonObject animator=tracks.has(id)?tracks.getAsJsonObject(id):null;
            // Awake clips scale the sleep-eye planes to zero; use their authored pose for nitwits.
            if(nitwitEyes&&group.get("name").getAsString().equals("eyes_sleep"))animator=null;
            if(group.get("name").getAsString().startsWith("headwear_")&&!group.get("name").getAsString().equals("headwear_"+accessory))continue;
            pose.pushPose();
            float[] position=sample(animator,"position");
            if(happyFace&&group.get("name").getAsString().startsWith("eyes_")){
                String name=group.get("name").getAsString();position=new float[]{0,0,name.equals("eyes_normal")?2.2F:name.equals("eyes_happy")?-2.2F:0};
            }
            String groupName=group.get("name").getAsString();
            // The rig tucks inactive eyes inside the body, where translucent passes can still reveal them.
            if(groupName.startsWith("eyes_")){
                boolean visible=(nitwitEyes||activeClip.equals("sleep"))?groupName.equals("eyes_sleep"):!groupName.equals("eyes_sleep")&&(groupName.equals("eyes_normal")?position[2]<1.1F:position[2]<-1.1F);
                if(!visible){pose.popPose();continue;}
            }
            move(pose,position,1);
            var origin=vec(group.getAsJsonArray("origin")); move(pose,origin,1);
            float[] rotation=vec(group.getAsJsonArray("rotation")),animation=sample(animator,"rotation");
            for(int j=0;j<3;j++)rotation[j]+=animation[j];
            rotate(pose,rotation);
            float[] scale=sampleScale(animator);if(scale[0]==0||scale[1]==0||scale[2]==0){pose.popPose();continue;}pose.scale(scale[0],scale[1],scale[2]);
            move(pose,origin,-1);
            renderNodes(branch.getAsJsonArray("children"),pose,vertices,light,overlay,r,g,b,alpha);
            pose.popPose();
        }
    }
    private float[] sampleScale(JsonObject animator){
        if(animator!=null&&animator.has("keyframes"))for(var k:animator.getAsJsonArray("keyframes"))if(k.getAsJsonObject().get("channel").getAsString().equals("scale"))return sample(animator,"scale");
        return new float[]{1,1,1};
    }
    /** Same authored root/body transforms as the mesh, for the item held at the snout. */
    public void mouthPose(PoseStack pose){
        pose.translate(0,1.5,0);pose.scale(1,-1,1);
        for(String name:List.of("root","body"))for(var entry:groups.entrySet())if(entry.getValue().get("name").getAsString().equals(name)){
            var group=entry.getValue();var tracks=clip.getAsJsonObject("animators");var a=tracks.has(entry.getKey())?tracks.getAsJsonObject(entry.getKey()):null;
            move(pose,sample(a,"position"),1);float[] origin=vec(group.getAsJsonArray("origin"));move(pose,origin,1);
            float[] rot=vec(group.getAsJsonArray("rotation")),anim=sample(a,"rotation");for(int j=0;j<3;j++)rot[j]+=anim[j];rotate(pose,rot);
            float[] scale=sampleScale(a);pose.scale(scale[0],scale[1],scale[2]);move(pose,origin,-1);
        }
        pose.translate(0,5.5/16,-10.2/16);pose.scale(.55F,.55F,.55F);
    }
    private void renderCube(JsonObject cube,PoseStack pose,VertexConsumer vertices,int light,int overlay,float r,float g,float b,float alpha) {
        if(cube.has("visibility")&&!cube.get("visibility").getAsBoolean())return;
        String cosmosName=cube.get("name").getAsString();
        if(kind==13){boolean eye=cosmosName.contains("eye"),nostril=cosmosName.startsWith("cosmic-nostril");
            if(cosmosPass==0&&(eye||nostril)||cosmosPass==1&&!eye||cosmosPass==2&&!nostril)return;
        }
        float[] lo=vec(cube.getAsJsonArray("from")),hi=vec(cube.getAsJsonArray("to")),o=vec(cube.getAsJsonArray("origin"));
        float x=lo[0],y=lo[1],z=lo[2],X=hi[0],Y=hi[1],Z=hi[2];
        float[][][] faces={{{x,Y,z},{X,Y,z},{X,y,z},{x,y,z}},{{X,Y,Z},{x,Y,Z},{x,y,Z},{X,y,Z}},
            {{X,Y,z},{X,Y,Z},{X,y,Z},{X,y,z}},{{x,Y,Z},{x,Y,z},{x,y,z},{x,y,Z}},
            {{x,Y,Z},{X,Y,Z},{X,Y,z},{x,Y,z}},{{x,y,z},{X,y,z},{X,y,Z},{x,y,Z}}};
        String[] names={"north","south","east","west","up","down"};
        float[][] normals={{0,0,-1},{0,0,1},{1,0,0},{-1,0,0},{0,1,0},{0,-1,0}};
        pose.pushPose();move(pose,o,1);
        if(cube.has("rotation"))rotate(pose,vec(cube.getAsJsonArray("rotation")));
        move(pose,o,-1);
        String name=cube.get("name").getAsString();
        boolean tint=flowing(kind)&&!name.contains("eye")&&!name.contains("nostril");
        for(int face=0;face<6;face++) {
            var data=cube.getAsJsonObject("faces").getAsJsonObject(names[face]);
            if(data.get("texture").isJsonNull())continue;
            var uv=data.getAsJsonArray("uv");float u=uv.get(0).getAsFloat()/textureWidth,v=uv.get(1).getAsFloat()/textureHeight,U=uv.get(2).getAsFloat()/textureWidth,V=uv.get(3).getAsFloat()/textureHeight;
            if(kind==13){
                if(cosmosPass==0){float offset=(colorAge%192F)/192F;u-=offset;U-=offset;v-=offset;V-=offset;}
            }
            float[][] tex={{u,v},{U,v},{U,V},{u,V}};
            if(kind==13&&cosmosClipRoot!=null){
                float shade=cosmosPass!=0?1:face==4?1:face==5?.76F:face==0?.96F:.88F;
                clippedFace(pose,vertices,faces[face],tex,light,overlay,r*shade,g*shade,b*shade,alpha);continue;
            }
            // Native coordinates reflect Y, so reverse winding while retaining outward normals.
            for(int i=3;i>=0;i--) {
                float[] p=faces[face][i],n=normals[face];
                float cr=r,cg=g,cb=b;
                if(kind==13&&cosmosPass==0){float depth=face==4?1:face==5?.76F:face==0?.96F:.88F;cr*=depth;cg*=depth;cb*=depth;}
                if(tint){
                    float shade=face==4?1:face==5?.72F:face==0?.95F:.86F;
                    if(kind==1){
                        float hue=(colorAge/120F+p[0]*.025F+p[1]*.025F+p[2]*.02F+colorSeed*.137F)%1;
                        int rgb=java.awt.Color.HSBtoRGB(hue,.28F,1);
                        cr*=((rgb>>16)&255)/255F*shade;cg*=((rgb>>8)&255)/255F*shade;cb*=(rgb&255)/255F*shade;
                    }else{
                        double phase=(p[0]*.045+p[1]*.06+p[2]*.025-colorAge/75F)%1;if(phase<0)phase++;
                        float shine=GLINT[(int)(phase*GLINT.length)];
                        float brightness=(kind==11?.9F+.1F*shine:kind==6?.78F+.22F*shine:.65F+.35F*shine)*shade;
                        cr*=brightness;cg*=brightness;cb*=brightness;
                    }
                }
                if(kind==9&&!name.contains("eye")){
                    // Redstone uses per-face shading to preserve the emissive red.
                    float shade=face==4?1:face==5?.72F:face==0?.95F:.86F;
                    cr*=shade;cg*=shade;cb*=shade;
                }
                var vertex=vertices.vertex(pose.last().pose(),p[0]/16,p[1]/16,p[2]/16).color(cr,cg,cb,alpha).uv(tex[i][0],tex[i][1])
                    .overlayCoords(overlay).uv2(light);
                // Rare skins already include face shading; avoid a second diffuse darkening.
                if(flowing(kind)||kind==9||kind==13)vertex.normal(0,1,0);else vertex.normal(pose.last().normal(),n[0],n[1],n[2]);
                vertex.endVertex();
            }
        }
        pose.popPose();
    }
    private void clippedFace(PoseStack pose,VertexConsumer vertices,float[][] points,float[][] uv,int light,int overlay,float r,float g,float b,float alpha){
        var transform=new org.joml.Matrix4f(cosmosClipRoot).mul(pose.last().pose());
        var input=new ArrayList<float[]>();for(int i=3;i>=0;i--)input.add(new float[]{points[i][0]/16,points[i][1]/16,points[i][2]/16,uv[i][0],uv[i][1]});
        var clipped=new ArrayList<float[]>();var a=input.get(input.size()-1);float ay=clipHeight(transform,a);
        for(var next:input){float by=clipHeight(transform,next);boolean insideA=ay<=cosmosClipY,insideB=by<=cosmosClipY;
            if(insideA!=insideB){float t=(cosmosClipY-ay)/(by-ay);var cut=new float[5];for(int j=0;j<5;j++)cut[j]=a[j]+(next[j]-a[j])*t;clipped.add(cut);}
            if(insideB)clipped.add(next);a=next;ay=by;
        }
        for(int i=1;i+1<clipped.size();i++)for(var point:new float[][]{clipped.get(0),clipped.get(i),clipped.get(i+1),clipped.get(i+1)})
            vertices.vertex(pose.last().pose(),point[0],point[1],point[2]).color(r,g,b,alpha).uv(point[3],point[4]).overlayCoords(overlay).uv2(light).normal(0,1,0).endVertex();
    }
    private static float clipHeight(org.joml.Matrix4f matrix,float[] p){return matrix.m01()*p[0]+matrix.m11()*p[1]+matrix.m21()*p[2]+matrix.m31();}

}
