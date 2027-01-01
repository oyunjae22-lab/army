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

    /** 재장전 완료 틱. */
    private static final Map<UUID, Integer> reloadTicks = new HashMap<>();
    private static final Map<UUID, Long> lastShot = new HashMap<>();
    private static final int RELOAD_TICKS = 40; // 2초

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(ArmoryNet.ReloadC2S.TYPE,
                (payload, ctx) -> ctx.server().execute(() -> startReload(ctx.player())));

        ServerPlayNetworking.registerGlobalReceiver(ArmoryNet.SelectorC2S.TYPE,
                (payload, ctx) -> ctx.server().execute(() -> toggleSelector(ctx.player())));

        ServerPlayNetworking.registerGlobalReceiver(ArmoryNet.AimC2S.TYPE,
                (payload, ctx) -> ctx.server().execute(() -> setAiming(ctx.player(), payload.aiming())));

        ServerPlayNetworking.registerGlobalReceiver(ArmoryNet.FireC2S.TYPE,
                (payload, ctx) -> ctx.server().execute(() -> pullTrigger(ctx.player(), payload.pulling())));

        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK
                .register(GunServerLogic::tickReloads);
    }

    private static ItemStack gunInHand(ServerPlayer p) {
        ItemStack s = p.getItemInHand(InteractionHand.MAIN_HAND);
        return GunItem.isGun(s) ? s : ItemStack.EMPTY;
    }

    // ───────── 조정간 ─────────
    public static void toggleSelector(ServerPlayer p) {
        ItemStack gun = gunInHand(p);
        if (gun.isEmpty()) return;
        GunState st = GunItem.state(gun);
        FireMode next = st.mode().next();
        GunItem.setState(gun, st.withMode(next));
        play(p, ((GunItem) gun.getItem()).type, "selector", 1.0F);
        p.displayClientMessage(Component.literal("조정간: " + next.label), true);
    }

    public static void setAiming(ServerPlayer p, boolean aiming) {
        ItemStack gun = gunInHand(p);
        if (gun.isEmpty()) return;
        GunItem.setState(gun, GunItem.state(gun).withAiming(aiming));
    }

    // ───────── 재장전 ─────────
    public static void startReload(ServerPlayer p) {
        ItemStack gun = gunInHand(p);
        if (gun.isEmpty()) return;
        GunType type = ((GunItem) gun.getItem()).type;
        if (GunItem.state(gun).ammo() >= type.magSize) return;
        if (reloadTicks.containsKey(p.getUUID())) return;

        reloadTicks.put(p.getUUID(), RELOAD_TICKS);
        play(p, type, "reload", 1.0F);
        p.displayClientMessage(Component.literal("장전 중..."), true);
    }

    private static void tickReloads(net.minecraft.server.MinecraftServer server) {
        if (reloadTicks.isEmpty()) return;
        reloadTicks.entrySet().removeIf(e -> {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null) return true;
            int left = e.getValue() - 1;
            if (left > 0) {
                e.setValue(left);
                return false;
            }
            ItemStack gun = gunInHand(p);
            if (!gun.isEmpty()) {
                GunType type = ((GunItem) gun.getItem()).type;
                GunItem.setState(gun, GunItem.state(gun).withAmmo(type.magSize));
                p.displayClientMessage(
                        Component.literal("장전 완료  " + type.magSize + " / " + type.magSize), true);
            }
            return true;
        });
    }

    // ───────── 발사 ─────────
    public static void pullTrigger(ServerPlayer p, boolean pulling) {
        if (!pulling) return;
        ItemStack gun = gunInHand(p);
        if (gun.isEmpty()) return;
        GunType type = ((GunItem) gun.getItem()).type;
        GunState st = GunItem.state(gun);

        if (!st.mode().canFire()) {                       // 안전
            p.displayClientMessage(Component.literal("조정간: 안전"), true);
            return;
        }
        if (reloadTicks.containsKey(p.getUUID())) return; // 장전 중

        long now = System.currentTimeMillis();
        if (now - lastShot.getOrDefault(p.getUUID(), 0L) < type.intervalMs) return;
        lastShot.put(p.getUUID(), now);

        if (st.ammo() <= 0) {                             // 빈 탄창
            play(p, type, "dry", 1.0F);
            p.displayClientMessage(Component.literal("탄창 비었음 — R 로 재장전"), true);
            return;
        }

        int shots = Math.min(st.mode().shotsPerPull(type.burst), st.ammo());
        for (int i = 0; i < shots; i++) shoot(p, type);
        GunItem.setState(gun, GunItem.state(gun).withAmmo(st.ammo() - shots));
    }

    private static void shoot(ServerPlayer p, GunType type) {
        ServerLevel level = p.level() instanceof ServerLevel sl ? sl : null;
        if (level == null) return;

        Vec3 eye = p.getEyePosition();
        Vec3 dir = p.getViewVector(1.0F);
        Vec3 end = eye.add(dir.scale(type.range));

        HitResult block = level.clip(new ClipContext(
                eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();

        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                p, eye, end, new AABB(eye, end).inflate(1.0D),
                e -> e != p && e.isAlive() && e.isPickable(), 0.0F);

        Vec3 impact = hit != null ? hit.getLocation() : end;
        if (hit != null) {
            Entity target = hit.getEntity();
            target.hurtServer(level, p.damageSources().playerAttack(p), type.damage);
        }

        level.sendParticles(ParticleTypes.SMOKE, impact.x, impact.y, impact.z, 2, 0, 0, 0, 0.01);
        play(p, type, "shot", 4.0F); // 볼륨 4 = 약 64블록까지 들림
    }

    /** 주변 사람도 듣도록 총을 든 위치에서 소리를 낸다. */
    private static void play(ServerPlayer p, GunType type, String kind, float volume) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(),
                ArmorySounds.get(type, kind), SoundSource.PLAYERS, volume, 1.0F);
    }

    private GunServerLogic() {}
}
