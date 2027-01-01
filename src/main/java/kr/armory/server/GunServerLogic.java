package kr.armory.server;

import kr.armory.item.FireMode;
import kr.armory.item.GunItem;
import kr.armory.item.GunState;
import kr.armory.item.GunType;
import kr.armory.net.ArmoryNet;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import kr.armory.ArmorySounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 발사·재장전·조정간을 서버 권한으로 처리한다. */
public final class GunServerLogic {

    private static final class Session {
        ItemStack stack;
        long next, reload, lastInput;
        int pending; boolean inspect; double heat; long lastShot;
        boolean held,ads;
        Session(ItemStack stack){this.stack=stack;}
    }
    private static final Map<UUID,Session> active=new HashMap<>();
    private static Session session(ServerPlayer p){
        ItemStack s=p.getMainHandItem();
        return active.compute(p.getUUID(),(id,v)->v==null||v.stack!=s?new Session(s):v);
    }
    private static void effect(ServerPlayer p,int kind,Vec3 pos){
        var fx=new ArmoryNet.Effect(p.getId(),kind,pos.x,pos.y,pos.z);
        for(ServerPlayer q:((ServerLevel)p.level()).players())
            if(q.distanceToSqr(p)<96*96 && ServerPlayNetworking.canSend(q,ArmoryNet.Effect.TYPE)) ServerPlayNetworking.send(q,fx);
    }
    private static boolean valid(ServerPlayer p){return p!=null&&p.isAlive()&&!p.isSpectator()&&GunItem.isGun(p.getMainHandItem());}
    public static void register(){
        ServerPlayNetworking.registerGlobalReceiver(ArmoryNet.FireC2S.TYPE,(msg,c)->{
            var p=c.player();if(!valid(p))return;
            var v=session(p);boolean press=msg.pulling()&&!v.held;
            v.held=msg.pulling();v.lastInput=p.level().getGameTime();
            if(!press||v.reload!=0||v.pending>0)return;
            var state=GunItem.state(v.stack);var t=((GunItem)v.stack.getItem()).type;
            if(state.mode()==FireMode.SAFE){p.sendOverlayMessage(Component.literal("조정간: 안전"));return;}
            if(state.ammo()<=0){play(p,t,"dry",1);p.sendOverlayMessage(Component.literal("R : 재장전"));return;}
            v.pending=state.mode()==FireMode.BURST?t.burst:1;
        });
        ServerPlayNetworking.registerGlobalReceiver(ArmoryNet.SelectorC2S.TYPE,(msg,c)->{
            var p=c.player();if(!valid(p))return;var v=session(p);
            var state=GunItem.state(v.stack);var t=((GunItem)v.stack.getItem()).type;
            if(v.reload!=0)return;var mode=state.mode().next();if(mode==FireMode.BURST&&t==GunType.AK12)mode=FireMode.SAFE;
            v.pending=0;v.held=false;
            GunItem.setState(v.stack,state.withMode(mode));play(p,t,"selector",1);
            p.sendOverlayMessage(Component.literal("조정간: "+mode.label));
        });
        ServerPlayNetworking.registerGlobalReceiver(ArmoryNet.AimC2S.TYPE,(msg,c)->{
            var p=c.player();if(!valid(p))return;var v=session(p);v.ads=msg.aiming()&&v.reload==0;
            GunItem.setState(v.stack,GunItem.state(v.stack).withAiming(v.ads));
        });
        ServerPlayNetworking.registerGlobalReceiver(ArmoryNet.InspectC2S.TYPE,(msg,c)->{
            var p=c.player();if(!valid(p))return;var v=session(p);if(v.reload!=0)return;
            v.inspect=true;v.reload=p.level().getGameTime()+36;v.ads=v.held=false;v.pending=0;
            GunItem.setState(v.stack,GunItem.state(v.stack).withAiming(false));effect(p,9,p.position());
        });
        ServerPlayNetworking.registerGlobalReceiver(ArmoryNet.ReloadC2S.TYPE,(msg,c)->{
            var p=c.player();if(!valid(p))return;var v=session(p);var t=((GunItem)v.stack.getItem()).type;
            if(v.reload!=0||GunItem.state(v.stack).ammo()>=t.magSize)return;
            boolean injured=(Wounds.get(p)&1)!=0;v.inspect=false;v.reload=p.level().getGameTime()+(injured?100:40);v.ads=false;v.pending=0;v.held=false;
            GunItem.setState(v.stack,GunItem.state(v.stack).withAiming(false));
            play(p,t,"reload",1);effect(p,injured?10:1,p.position());p.sendOverlayMessage(Component.literal("장전 중…"));
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s->{active.clear();flights.clear();Wounds.flags.clear();Wounds.locked.clear();});
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server->{
            // Advance only rounds which existed at the start of this tick.
            flights.removeIf(Flight::advance);
            var it=active.entrySet().iterator();while(it.hasNext()){
                var e=it.next();var p=server.getPlayerList().getPlayer(e.getKey());var v=e.getValue();
                if(!valid(p)||p.getMainHandItem()!=v.stack){it.remove();continue;}
                tick(p,v);
            }
            for(var p:server.getPlayerList().getPlayers()){
                var v=active.get(p.getUUID());Wounds.tick(p,v!=null&&v.reload!=0&&!v.inspect);
            }
        });
    }
    private static void tick(ServerPlayer p,Session v){
        long now=p.level().getGameTime();var t=((GunItem)v.stack.getItem()).type;
        var st=GunItem.state(v.stack);
        if(v.reload!=0){
            if(v.inspect){
                if(now==v.reload-22)p.sendOverlayMessage(Component.literal("잔탄: "+st.ammo()+" / "+t.magSize));
                if(now>=v.reload){v.reload=0;v.inspect=false;}return;
            }
            if(now>=v.reload){v.reload=0;GunItem.setState(v.stack,st.withAmmo(t.magSize));p.sendOverlayMessage(Component.literal("30 / 30"));}
            return;
        }
        if(st.mode()==FireMode.AUTO && now-v.lastInput>6)v.held=false;
        if(v.pending==0&&!(v.held&&st.mode()==FireMode.AUTO))return;
        if(st.ammo()<=0||!st.mode().canFire()){v.pending=0;return;}
        // Integer phase accumulation: 1200 ticks/minute, never catch up multiple shots in one tick.
        long phase=now*t.rpm;
        if(phase<v.next)return;
        if(phase-v.next>=t.rpm)v.next=phase;
        v.next+=1200;
        if(v.pending>0)v.pending--;
        shoot(p,t);GunItem.setState(v.stack,st.withAmmo(st.ammo()-1));
    }
    private static void shoot(ServerPlayer p, GunType type) {
        ServerLevel level = (ServerLevel)p.level();
        if (level == null) return;

        Vec3 eye = p.getEyePosition();
        Vec3 view = p.getViewVector(1.0F);
        Vec3 right = view.cross(new Vec3(0,1,0));
        if(right.lengthSqr()<1e-8) right = new Vec3(1,0,0);
        right=right.normalize();
        var session=session(p); long now=level.getGameTime();
        session.heat=Math.max(0,session.heat-(now-session.lastShot)*.14);session.lastShot=now;
        double move=Math.min(1,Math.hypot(p.getX()-p.xo,p.getZ()-p.zo)*4);
        double sigma=(session.ads?.0026+.0012*session.heat:.035+.009*session.heat)*(1+move*.75+(p.isSprinting()?.6:0))*((Wounds.get(p)&2)!=0?2:1);
        session.heat=Math.min(5,session.heat+1);
        var rng = p.getRandom();
        Vec3 dir=view.add(right.scale(sigma*rng.nextGaussian()))
            .add(right.cross(view).scale(sigma*rng.nextGaussian())).normalize();
        flights.add(new Flight(level,p,type,eye,dir));
        effect(p,0,eye.add(dir.scale(1.6)));
        play(p,type,"shot",4f);
    }

    private static final java.util.List<Flight> flights=new java.util.ArrayList<>();
    private static final double SPEED_MPS=943.0;
    private static final class Flight {
        final ServerLevel world;
        final ServerPlayer owner;
        final GunType gun;
        final Vec3 direction;
        Vec3 at;
        double remaining; final java.util.Set<UUID> heard=new java.util.HashSet<>();
        Flight(ServerLevel level, ServerPlayer shooter, GunType type, Vec3 start, Vec3 vector){
            world=level;owner=shooter;gun=type;at=start;direction=vector;remaining=type.range;
        }
        boolean advance(){
            if(owner.isRemoved()||owner.level()!=world)return true;
            double step=Math.min(remaining,SPEED_MPS/20.0);
            Vec3 end=at.add(direction.scale(step));
            var block=world.clip(new ClipContext(at,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,owner));
            boolean solid=block.getType()==HitResult.Type.BLOCK;
            if(solid)end=block.getLocation();
            EntityHitResult entity=ProjectileUtil.getEntityHitResult(owner,at,end,new AABB(at,end).inflate(1),
                e->e!=owner&&e.isAlive()&&!e.isSpectator()&&e.isPickable(),at.distanceToSqr(end));
            if(entity!=null)end=entity.getLocation();
            double length=at.distanceTo(end);
            var trail=new ArmoryNet.Trail(at.x,at.y,at.z,end.x,end.y,end.z);
            for(var q:world.players()){
                if(!ServerPlayNetworking.canSend(q,ArmoryNet.Trail.TYPE))continue;
                Vec3 eye=q.getEyePosition();double proj=eye.subtract(at).dot(direction);
                Vec3 close=at.add(direction.scale(Math.clamp(proj,0.,length)));
                double dist=eye.distanceTo(close);if(dist>96&&q!=owner)continue;
                ServerPlayNetworking.send(q,trail);
                if(q!=owner&&proj>=0&&proj<=length&&dist<3.5&&(entity==null||entity.getEntity()!=q)&&!heard.contains(q.getUUID())
                    &&world.clip(new ClipContext(close,eye,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,q)).getType()==HitResult.Type.MISS){
                    heard.add(q.getUUID());ServerPlayNetworking.send(q,new ArmoryNet.Effect(owner.getId(),11,close.x,close.y,close.z));
                }
            }
            if(entity!=null){
                Wounds.damage(world,owner,entity.getEntity(),end,gun.damage);
                return true;
            }
            if(solid){
                var face=block.getDirection();
                Vec3 outside=end.add(face.getStepX()*.012,face.getStepY()*.012,face.getStepZ()*.012);
                world.sendParticles(ParticleTypes.SMOKE,outside.x,outside.y,outside.z,4,.036,.036,.036,.014);
                // kind 2..7: an impact, independent of whether the shooter is visible.
                var fx=new ArmoryNet.Effect(owner.getId(),2+face.ordinal(),end.x,end.y,end.z);
                for(ServerPlayer q:world.players())if((q==owner||q.position().distanceToSqr(end)<96*96)
                    && ServerPlayNetworking.canSend(q,ArmoryNet.Effect.TYPE)) ServerPlayNetworking.send(q,fx);
                return true;
            }
            at=end;remaining-=step;return remaining<1e-7;
        }
    }

    /** 주변 사람도 듣도록 총을 든 위치에서 소리를 낸다. */
    private static void play(ServerPlayer p, GunType type, String kind, float volume) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(),
                ArmorySounds.get(type, kind), SoundSource.PLAYERS, volume, 1.0F);
    }

    private GunServerLogic() {}
}
