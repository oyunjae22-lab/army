package kr.armory.client;

import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.io.*;
import java.util.*;
import kr.armory.Armory;
import kr.armory.client.key.ArmoryKeys;
import kr.armory.item.*;
import kr.armory.net.ArmoryNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public final class RifleView {
    record Bone(float[] pivot,float[] v){}
    record Model(float[] anchor,float[] sight,float[] muzzle,float[] left,float[] mag,float[] selector,float selectorSign,float selectorMs,
        Map<String,Bone> bones,Map<String,Map<String,float[][]>> fire){}
    static class Motion {
        long shot=time()-100000,reload=time()-100000,last,change;
        float ads,angle,from,target,kick,side; int duration=2000;boolean inspect,one;
        GunType gun;
    }
    static final Map<Integer,Motion> motions=new HashMap<>();
    static final Map<GunType,Model> models=new EnumMap<>(GunType.class);
    static long time(){return System.nanoTime()/1000000L;}
    static Motion motion(int id){return motions.computeIfAbsent(id,i->new Motion());}
    public static void reset(){motions.clear();}
    static Model load(GunType gun){
        try(var reader=new InputStreamReader(Objects.requireNonNull(RifleView.class.getResourceAsStream("/assets/armory/geo/"+gun.key+".json")),java.nio.charset.StandardCharsets.UTF_8)){
            return new Gson().fromJson(reader,Model.class);
        }catch(IOException ex){throw new UncheckedIOException(ex);}
    }
    public static void effect(ArmoryNet.Effect fx){
        var mc=Minecraft.getInstance();var level=mc.level;if(level==null)return;
        if(fx.kind()==8){Handling.update(fx);return;}
        if(fx.kind()==11){var q=new Vec3(fx.x(),fx.y(),fx.z());if(mc.player!=null){
            float vol=(float)Math.clamp(1-mc.player.getEyePosition().distanceTo(q)*.22,.2,1.);
            level.playLocalSound(q.x,q.y,q.z,kr.armory.ArmorySounds.get(GunType.K2C1,"pass"),net.minecraft.sounds.SoundSource.PLAYERS,vol,.94f+(float)Math.random()*.12f,false);}return;}
        if(fx.kind()>=2&&fx.kind()<8){EmbeddedRounds.hit(level,fx);return;}
        var shooter=level.getEntity(fx.id());if(shooter==null)return;
        Motion m=motion(fx.id());
        if(fx.kind()==1||fx.kind()==9||fx.kind()==10){m.inspect=fx.kind()==9;m.one=fx.kind()==10;m.duration=m.inspect?1800:m.one?5000:2000;m.reload=time();if(shooter==mc.player)ArmoryKeys.aiming=false;return;}
        m.kick=Math.min(2.6f,1+m.kick*(1-curve((time()-m.shot)/250f)));m.side=(float)Math.random()-.5f;
        if(shooter==mc.player)Handling.kick();m.shot=time();
        Vec3 origin=shooter.getEyePosition();Vec3 d=new Vec3(fx.x(),fx.y(),fx.z()).subtract(origin);
        double length=d.length();if(length<1)return;
        Vec3 axis=d.normalize();Vec3 offset=axis.cross(new Vec3(0,1,0)).scale(.12).add(0,-.11,0);
        for(double r=1;r<length;r+=Math.max(.55,length/24)){
            Vec3 q=origin.add(axis.scale(r)).add(offset.scale(1-r/length));

            if(r<3)level.addParticle(ParticleTypes.SMOKE,q.x,q.y,q.z,axis.x*.035,.012,axis.z*.035);
        }
    }
    static float curve(float f){f=Math.clamp(f,0f,1f);return f*f*(3-2*f);}
    public static void first(PoseStack ignored,SubmitNodeCollector nodes,LocalPlayer p,int light){
        ItemStack stack=p.getMainHandItem();GunType gun=((GunItem)stack.getItem()).type;
        Model g=models.computeIfAbsent(gun,RifleView::load);Motion m=motion(p.getId());
        long now=time();float dt=Math.clamp((now-m.last)/160f,0f,1f);m.last=now;
        m.ads=Math.clamp(m.ads+(ArmoryKeys.aiming?dt:-dt),0f,1f);
        float hip=1-curve(m.ads),sign=p.getMainArm()==HumanoidArm.RIGHT?1:-1;
        // Independent view space: camera pitch and walking sway never move the sight axis.
        PoseStack ps=new PoseStack();
        float walk=(float)Math.min(1,Math.hypot(p.getX()-p.xo,p.getZ()-p.zo)*4.5);
        float amp=(.22f+.78f*hip)*(p.isSprinting()?1.6f:1);
        float sway=(float)Math.sin(now*.011)*walk*amp;
        float bob=(float)Math.sin(now*.022)*walk*amp;
        float kick=m.kick*(1-curve((now-m.shot)/165f))*(.30f+hip*.87f);
        float shake=(Handling.bits(p.getId())&2)!=0?(float)Math.sin(now*.045)*.75f:0;
        float r=(now-m.reload)/(float)m.duration;
        float tilt=curve(r*4)*(1-curve((r-.74f)*4));
        ps.pushPose();ps.translate(sign*.036f*hip+.009f*sway,-.058f*hip+.008f*bob-.035f*tilt,-.445f-.036f*hip+.026f*kick);
        ps.mulPose(Axis.YP.rotationDegrees(sign*1.7f*hip+.8f*sway+kick*m.side*3+shake));
        ps.mulPose(Axis.XP.rotationDegrees(6.45f*hip+kick*2.25f+.35f*bob+.12f*(float)Math.sin(now*.0027)+shake*.6f));
        ps.mulPose(Axis.ZP.rotationDegrees(tilt*(m.one?-57:m.inspect?32:12)+sway*1.4f));
        ps.scale(.0185f,.0185f,.0185f);
        ps.translate(0,-g.sight[1],-g.sight[2]);
        float pull=draw(ps,nodes,stack,light,p.getId(),true);
        if(!p.isInvisible()){
            var skin=p.getSkin();Identifier tex=skin.body().texturePath();boolean slim=skin.model().toString().equalsIgnoreCase("slim");
            float single=m.one?tilt:0;
            float grab=m.one?curve(pull*3):0;
            arm(ps,nodes,tex,light,sign,sign*1.25f,g.anchor[1]+.55f-(sign<0?single*21:grab*10*pull),g.anchor[2]-.5f+(sign>0?(g.mag[2]-g.anchor[2])*grab:0),slim,false);
            float a=curve(pull*3)*(1-single);
            arm(ps,nodes,tex,light,-sign,-sign*1.25f,(g.left[1]-.3f)*(1-a)+(5-(m.inspect?3:13)*pull)*a-(sign>0?single*21:0),g.left[2]*(1-a)+(g.mag[2]+(m.inspect?7*pull:0))*a,slim,true);
        }
        ps.popPose();
    }
    public static void third(PoseStack ps,SubmitNodeCollector nodes,AvatarRenderState a,int light,float yaw,float pitch){
        ps.pushPose();float sign=a.mainArm==HumanoidArm.RIGHT?1:-1;
        ps.translate(0,a.isCrouching?.28f:.10f,0);ps.mulPose(Axis.YP.rotationDegrees(yaw));ps.mulPose(Axis.XP.rotationDegrees(pitch));
        ps.translate(-sign*.085f,0,-.09f);ps.scale(-.018f,-.018f,.018f);ps.translate(0,-13,-28);
        var action=motion(a.id);float progress=(time()-action.reload)/(float)action.duration;
        ps.mulPose(Axis.ZP.rotationDegrees((action.one?-50:action.inspect?28:10)*curve(progress*4)*(1-curve((progress-.74f)*4))));
        draw(ps,nodes,a.getMainHandItemStack(),light,a.id,false);ps.popPose();
    }
    static float sample(float[][] a,float t,int j){
        if(a==null)return 0;for(int i=1;i<a.length;i++)if(t<=a[i][0]){
            float u=Math.clamp((t-a[i-1][0])/Math.max(.00001f,a[i][0]-a[i-1][0]),0f,1f);
            return a[i-1][j]*(1-u)+a[i][j]*u;
        }return a[a.length-1][j];
    }
    static float draw(PoseStack ps,SubmitNodeCollector nodes,ItemStack stack,int light,int id,boolean first){
        GunType gun=((GunItem)stack.getItem()).type;Model g=models.computeIfAbsent(gun,RifleView::load);
        Motion m=motion(id);long now=time();GunState st=GunItem.state(stack);
        // BB4 uses the opposite X rotation convention from BB5.
        int mode=switch(st.mode()){case SAFE->0;case SEMI->1;case AUTO->2;case BURST->gun==GunType.AK12?0:3;};
        float goal=g.selector[mode]*g.selectorSign;goal+=360f*Math.round((m.angle-goal)/360f);
        if(m.gun!=gun){m.gun=gun;m.from=m.target=m.angle=goal;}
        if(goal!=m.target){m.from=m.angle;m.target=goal;m.change=now;}
        m.angle=m.from+(goal-m.from)*curve((now-m.change)/g.selectorMs);
        float age=now-m.shot,rt=(now-m.reload)*2000f/m.duration;
        float pull=curve((rt-180)/450f)*(1-curve((rt-1030)/490f));
        float t=age*.0038f;
        Identifier tex=Armory.id("textures/gun/"+gun.key+".png");
        for(var entry:g.bones.entrySet()){
            String k=entry.getKey();Bone b=entry.getValue();float[] o=b.pivot;
            
            if(k.equals("feed_round")||(k.equals("casing")&&(t<.12f||t>.37f)))continue;
            ps.pushPose();
            if(k.equals("magazine")){
                ps.translate(m.inspect?-4*pull:0,m.inspect?-3*pull:-13*pull,m.inspect?7*pull:0);
                if(m.inspect)ps.mulPose(Axis.XP.rotationDegrees(-26*pull));
            }
            ps.translate(o[0],o[1],o[2]);
            if(k.equals("selector"))ps.mulPose(Axis.XP.rotationDegrees(m.angle));
            var anim=g.fire.get(k);
            if(anim!=null&&t>=0&&t<.5f){
                var pos=anim.get("position");var rot=anim.get("rotation");
                ps.translate(sample(pos,t,1),sample(pos,t,2),sample(pos,t,3));
                if(rot!=null){ps.mulPose(Axis.ZP.rotationDegrees(sample(rot,t,3)));ps.mulPose(Axis.YP.rotationDegrees(sample(rot,t,2)));ps.mulPose(Axis.XP.rotationDegrees(sample(rot,t,1)));}
            }
            ps.translate(-o[0],-o[1],-o[2]);mesh(ps,nodes,tex,light,b.v,-1,false);ps.popPose();
        }
        if(age>=0&&age<54){
            ps.pushPose();ps.translate(g.muzzle[0],g.muzzle[1],g.muzzle[2]);
            ps.mulPose(Axis.ZP.rotationDegrees(m.shot%360));float size=(1-age/82f)*(.85f+(m.shot%11)*.03f);
            ps.scale(size,size,size);int color=((int)(255*(1-age/54f))<<24)|0xffffff;
            Identifier flash=Armory.id("textures/gun/flash.png");
            quad(ps,nodes,flash,15728880,new float[]{-6,6,0,-6,-6,0,6,-6,0,6,6,0},0,0,.5f,1,color,true);
            for(int i=0;i<2;i++){
                ps.mulPose(Axis.ZP.rotationDegrees(90));
                quad(ps,nodes,flash,15728880,new float[]{0,5,0,0,-5,0,0,-5,-14,0,5,-14},.5f,0,1,1,color,true);
            }ps.popPose();
        }return pull;
    }
    static void mesh(PoseStack ps,SubmitNodeCollector nodes,Identifier tex,int light,float[] v,int color,boolean glow){
        nodes.submitCustomGeometry(ps,glow?RenderTypes.entityTranslucentEmissive(tex):RenderTypes.entityCutout(tex),(pose,out)->{
            for(int i=0;i<v.length;i+=8)out.addVertex(pose,v[i],v[i+1],v[i+2]).setColor(color)
                .setUv(v[i+3],v[i+4]).setOverlay(655360).setLight(light).setNormal(pose,v[i+5],v[i+6],v[i+7]);
        });
    }
    static void quad(PoseStack ps,SubmitNodeCollector n,Identifier tex,int light,float[] p,float u,float v,float u2,float v2,int color,boolean glow){
        float[] data=new float[32];
        var normal=new org.joml.Vector3f(p[3]-p[0],p[4]-p[1],p[5]-p[2]).cross(p[6]-p[0],p[7]-p[1],p[8]-p[2]).normalize();
        for(int i=0;i<4;i++){int j=i*8;System.arraycopy(p,i*3,data,j,3);data[j+3]=i<2?u:u2;data[j+4]=i==0||i==3?v:v2;data[j+5]=normal.x;data[j+6]=normal.y;data[j+7]=normal.z;}
        mesh(ps,n,tex,light,data,color,glow);
    }
    static void arm(PoseStack ps,SubmitNodeCollector n,Identifier skin,int light,float side,float x,float y,float z,boolean slim,boolean support){
        ps.pushPose();ps.translate(x,y,z);
        // Keep the palm on its contact point. Bend the forearm downward, clear of the sights.
        var dir=new org.joml.Vector3f(side*(support?8.4f:9.5f)-x,(support?-2f:-5f)-y,(support?15f:23f)-z);
        float len=dir.length();dir.normalize();
        ps.mulPose(new Quaternionf().rotationTo(0,1,0,dir.x,dir.y,dir.z));
        int w=slim?3:4;
        for(int layer=0;layer<2;layer++){
            float a=w*.59f+layer*.16f,b=2.36f+layer*.16f,h=len;
            float u=side>0?40:(layer==0?32:48),v=side>0?16+16*layer:48;
            float[][] faces={{-a,h,-b,-a,0,-b,a,0,-b,a,h,-b},{a,h,-b,a,0,-b,a,0,b,a,h,b},{a,h,b,a,0,b,-a,0,b,-a,h,b},{-a,h,b,-a,0,b,-a,0,-b,-a,h,-b},{-a,0,b,-a,0,-b,a,0,-b,a,0,b}};
            float[] left={4,4+w,8+w,0,4+w};int[] widths={w,4,w,4,w};
            for(int i=0;i<5;i++)quad(ps,n,skin,light,faces[i],(u+left[i])/64,(v+(i==4?0:4))/64,(u+left[i]+widths[i])/64,(v+(i==4?4:16))/64,-1,false);
        }ps.popPose();
    }
}
