package kr.armory.client;

import java.util.*;
import kr.armory.Armory;
import kr.armory.net.ArmoryNet;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

// Cosmetic marks only: never replace a block or create a ticking entity.
final class EmbeddedRounds {
    static final int LIMIT=256, LIFETIME=20*120;
    record Mark(BlockPos block,BlockState state,Vec3 point,Direction face,long until,float roll,int light){}
    private static final ArrayDeque<Mark> marks=new ArrayDeque<>();
    private static volatile List<Mark> frame=List.of();
    private static ClientLevel current;
    private static final Identifier TEX=Armory.id("textures/gun/impact.png");
    private static final float[] MODEL=build();
    private static void sync(ClientLevel level){
        if(current!=level){trails.clear();marks.clear();frame=List.of();current=level;}
    }
    static void hit(ClientLevel level,ArmoryNet.Effect fx){
        sync(level);
        int i=fx.kind()-2;if(i<0||i>=Direction.values().length)return;
        Direction face=Direction.values()[i];Vec3 point=new Vec3(fx.x(),fx.y(),fx.z());
        Vec3 normal=new Vec3(face.getStepX(),face.getStepY(),face.getStepZ());
        BlockPos block=BlockPos.containing(point.subtract(normal.scale(.0005)));
        BlockState state=level.getBlockState(block);if(state.isAir())return;
        if(marks.size()>=LIMIT)marks.removeFirst();
        int light=net.minecraft.client.renderer.LevelRenderer.getLightCoords(level,block.relative(face));
        marks.addLast(new Mark(block,state,point.add(normal.scale(.0015)),face,level.getGameTime()+LIFETIME,
                (float)(Math.random()*Math.PI*2),light));
    }
    static void register(){
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            var level=mc.level;sync(level);if(level==null)return;
            trails.removeIf(t->RifleView.time()>t.start+t.ms);int count=marks.size();
            marks.removeIf(m->level.getGameTime()>=m.until||level.getBlockState(m.block)!=m.state);
            if(count!=marks.size()||!marks.isEmpty()||!frame.isEmpty())frame=List.copyOf(marks);
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(ctx->{
            Vec3 eye=ctx.levelState().cameraRenderState.pos;
            var ps=ctx.poseStack();long now=RifleView.time();
            for(var t:trails){
                double k=(now-t.start)/t.ms;
                if(k<0||k>1)continue;
                for(int j=0;j<3;j++){
                    Vec3 d=t.a.add(t.delta.scale(Math.max(0,k-j*.017))).subtract(eye);
                    if(d.lengthSqr()<.16)continue;
                    Vec3 norm=d.normalize().scale(-1);float size=(float)Math.clamp(d.length()*.004,.028,.22)*(1-j*.24f);
                    ps.pushPose();ps.translate(d.x,d.y,d.z);ps.mulPose(new Quaternionf().rotationTo(0,0,1,(float)norm.x,(float)norm.y,(float)norm.z));
                    ps.scale(size,size,size);RifleView.mesh(ps,ctx.submitNodeCollector(),GOLD,0xF000F0,SPRITE,j==0?-1:0x70ffffff,true);ps.popPose();
                }
            }
            for(Mark m:frame){
                Vec3 d=m.point.subtract(eye);if(d.lengthSqr()>48*48)continue;
                Direction f=m.face;ps.pushPose();ps.translate(d.x,d.y,d.z);
                ps.mulPose(new Quaternionf().rotationTo(0,0,1,f.getStepX(),f.getStepY(),f.getStepZ()).rotateZ(m.roll));
                RifleView.mesh(ps,ctx.submitNodeCollector(),TEX,m.light,MODEL,-1,false);ps.popPose();
            }
        });
    }
    record Segment(Vec3 a,Vec3 delta,long start,double ms){}
    static final List<Segment> trails=new java.util.concurrent.CopyOnWriteArrayList<>();
    static final Identifier GOLD=Armory.id("textures/gun/gold.png");
    static void trail(ArmoryNet.Trail t){
        var a=new Vec3(t.x(),t.y(),t.z());var delta=new Vec3(t.u(),t.v(),t.w()).subtract(a);
        if(trails.size()<256)trails.add(new Segment(a,delta,RifleView.time(),Math.max(16.,delta.length()*1000/943)));
    }
    static float[] square(float r){return new float[]{-r,r,0,0,0,0,0,1,-r,-r,0,0,1,0,0,1,r,-r,0,1,1,0,0,1,r,r,0,1,0,0,0,1};}
    static final float[] SPRITE=square(1);
    private static float[] build(){return square(.039f);}
}
