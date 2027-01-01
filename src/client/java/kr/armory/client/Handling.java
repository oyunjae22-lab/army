package kr.armory.client;
import java.util.*;
import kr.armory.client.key.ArmoryKeys;
import kr.armory.net.ArmoryNet;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Pose;

public final class Handling {
    record State(int mask,boolean lock,long until){}
    static final Map<Integer,State> states=new HashMap<>();
    static float pitch,yaw,limp,step;
    static Object player;
    static void update(ArmoryNet.Effect fx){states.put(fx.id(),new State((int)fx.x(),fx.y()>0,RifleView.time()+1800));}
    public static int bits(int id){var s=states.get(id);return s==null?0:s.mask;}
    static void kick(){
        var p=Minecraft.getInstance().player;if(p==null)return;
        float f=(ArmoryKeys.aiming?.43f:1.15f)*((bits(p.getId())&2)!=0?1.45f:1);
        pitch+=f;yaw+=(float)(Math.random()-.5)*f;
        p.setXRot(Math.max(-89.9f,p.getXRot()-f));p.setYRot(p.getYRot()+yaw*.35f);
    }
    public static boolean busy(){var p=Minecraft.getInstance().player;if(p==null)return false;
        var m=RifleView.motion(p.getId());return RifleView.time()-m.reload<m.duration;}
    public static void tick(Minecraft mc){
        var p=mc.player;
        if(player!=p){player=p;states.clear();pitch=yaw=limp=step=0;}
        if(p==null)return;
        states.values().removeIf(s->s.until<RifleView.time());
        var state=states.get(p.getId());int flags=bits(p.getId()),legs=flags&12;
        boolean lock=state!=null&&state.lock;
        float decay=(flags&2)!=0?.105f:.18f;
        float prev=limp;limp=0;
        if(legs==4||legs==8){double walk=Math.hypot(p.getX()-p.xo,p.getZ()-p.zo);
            if(walk>.003){step+=Math.min(.7f,(float)walk*4);limp=(float)Math.sin(step)*.85f;}}
        if(pitch!=0||limp!=prev)p.setXRot(Math.clamp(p.getXRot()+pitch*decay+limp-prev,-90f,90f));
        p.setYRot(p.getYRot()-yaw*.35f*decay);pitch*=1-decay;yaw*=1-decay;
        var o=mc.options;
        if(legs!=0||lock){p.setSprinting(false);o.keySprint.setDown(false);}
        if(legs==12||lock){o.keyJump.setDown(false);if(p.getDeltaMovement().y>0)p.setDeltaMovement(p.getDeltaMovement().x,0,p.getDeltaMovement().z);}
        if(legs==12){o.keyShift.setDown(false);p.setShiftKeyDown(false);p.setPose(Pose.SWIMMING);}
        if(lock){o.keyUp.setDown(false);o.keyDown.setDown(false);o.keyLeft.setDown(false);o.keyRight.setDown(false);p.setDeltaMovement(0,p.getDeltaMovement().y,0);}
    }
    public static boolean pose(net.minecraft.client.model.player.PlayerModel m,int id){
        int flags=bits(id);if((flags&12)!=12)return false;
        float cycle=(float)Math.sin(RifleView.time()*.006);var level=Minecraft.getInstance().level;
        var p=level==null?null:level.getEntity(id);if(p==null||Math.hypot(p.getX()-p.xo,p.getZ()-p.zo)<.001)cycle=0;
        m.leftArm.xRot=-.3f;m.rightArm.xRot=-2.45f+cycle*.65f;m.rightArm.yRot=-.3f;
        m.leftLeg.xRot=m.rightLeg.xRot=0;return true;
    }
    public static boolean one(int id){var m=RifleView.motion(id);return m.one&&RifleView.time()-m.reload<m.duration;}
}
