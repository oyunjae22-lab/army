package kr.armory.server;
import kr.armory.Armory;
import kr.armory.net.ArmoryNet;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import java.util.*;

final class Wounds {
    static final Map<ServerPlayer,Integer> flags=new WeakHashMap<>();
    static int get(ServerPlayer p){return flags.getOrDefault(p,0);}
    static int zone(Entity e,Vec3 point){
        var box=e.getBoundingBox();double h=(point.y-box.minY)/Math.max(.01,box.getYsize());
        if(!(e instanceof ServerPlayer p))return e instanceof LivingEntity&&h>=.76?-1:0;
        double a=Math.toRadians(p.yBodyRot),x=point.x-p.getX(),z=point.z-p.getZ();
        double side=(x*Math.cos(a)+z*Math.sin(a))/Math.max(.01,box.getXsize());
        if(p.getPose()==Pose.SWIMMING)h=.5+(z*Math.cos(a)-x*Math.sin(a))/Math.max(.01,box.getZsize());
        if(h>=.76)return -1;
        if(h<.40)return side>=0?4:8;
        return Math.abs(side)<.30?0:side>0?1:2;
    }
    static void damage(ServerLevel w,ServerPlayer owner,Entity e,Vec3 hit,float base){
        int zone=zone(e,hit);float mult=zone==-1?(e instanceof ServerPlayer?2.5f:3.5f):1f;
        if(e.hurtServer(w,owner.damageSources().playerAttack(owner),base*mult)&&zone>0&&e instanceof ServerPlayer p&&p.isAlive()){
            flags.put(p,get(p)|zone);sync(p,get(p),false);
        }
    }
    static void sync(ServerPlayer p,int bits,boolean lock){
        var fx=new ArmoryNet.Effect(p.getId(),8,bits,lock?1:0,0);
        for(var q:((ServerLevel)p.level()).players())if((p==q||q.distanceToSqr(p)<96*96)&&ServerPlayNetworking.canSend(q,ArmoryNet.Effect.TYPE))ServerPlayNetworking.send(q,fx);
    }
    static final Set<ServerPlayer> locked=Collections.newSetFromMap(new WeakHashMap<>());
    static void tick(ServerPlayer p,boolean lock){
        if(!p.isAlive()||p.isSpectator()){flags.remove(p);lock=false;}
        int bits=get(p),legs=bits&12;boolean changed=lock?locked.add(p):locked.remove(p);
        var attr=p.getAttribute(Attributes.MOVEMENT_SPEED);var key=Armory.id("mobility");
        double amount=lock?-1:legs==12?-.88:legs!=0?-.5:0;
        if(attr!=null){var old=attr.getModifier(key);
            if(old!=null&&old.amount()!=amount)attr.removeModifier(key);
            if(amount!=0&&attr.getModifier(key)==null)attr.addTransientModifier(new AttributeModifier(key,amount,AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));}
        if(legs!=0||lock)p.setSprinting(false);
        if(legs==12){p.setShiftKeyDown(false);p.setPose(Pose.SWIMMING);}
        if(lock)p.setDeltaMovement(0,p.getDeltaMovement().y,0);
        if(changed||(bits!=0||lock)&&p.tickCount%10==0)sync(p,bits,lock);
    }
}
