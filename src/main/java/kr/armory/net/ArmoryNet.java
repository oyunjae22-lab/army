package kr.armory.net;

import kr.armory.Armory;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class ArmoryNet {

    /** 재장전 (R). */
    public record InspectC2S() implements CustomPacketPayload {
        public static final Type<InspectC2S> TYPE = new Type<>(Armory.id("inspect"));
        public static final StreamCodec<RegistryFriendlyByteBuf, InspectC2S> CODEC =
                StreamCodec.unit(new InspectC2S());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
    public record Trail(double x,double y,double z,double u,double v,double w) implements CustomPacketPayload {
        public static final Type<Trail> TYPE=new Type<>(Armory.id("trail"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Trail> CODEC=StreamCodec.composite(
            ByteBufCodecs.DOUBLE,Trail::x,ByteBufCodecs.DOUBLE,Trail::y,ByteBufCodecs.DOUBLE,Trail::z,
            ByteBufCodecs.DOUBLE,Trail::u,ByteBufCodecs.DOUBLE,Trail::v,ByteBufCodecs.DOUBLE,Trail::w,Trail::new);
        public Type<Trail> type(){return TYPE;}
    }
    public record ReloadC2S() implements CustomPacketPayload {
        public static final Type<ReloadC2S> TYPE = new Type<>(Armory.id("reload"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ReloadC2S> CODEC =
                StreamCodec.unit(new ReloadC2S());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** 조정간 전환 (B). */
    public record SelectorC2S() implements CustomPacketPayload {
        public static final Type<SelectorC2S> TYPE = new Type<>(Armory.id("selector"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SelectorC2S> CODEC =
                StreamCodec.unit(new SelectorC2S());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** 조준 켜기/끄기 (우클릭). */
    public record AimC2S(boolean aiming) implements CustomPacketPayload {
        public static final Type<AimC2S> TYPE = new Type<>(Armory.id("aim"));
        public static final StreamCodec<RegistryFriendlyByteBuf, AimC2S> CODEC =
                StreamCodec.composite(ByteBufCodecs.BOOL, AimC2S::aiming, AimC2S::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** 방아쇠 (좌클릭). */
    public record FireC2S(boolean pulling) implements CustomPacketPayload {
        public static final Type<FireC2S> TYPE = new Type<>(Armory.id("fire"));
        public static final StreamCodec<RegistryFriendlyByteBuf, FireC2S> CODEC =
                StreamCodec.composite(ByteBufCodecs.BOOL, FireC2S::pulling, FireC2S::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Effect(int id, int kind, double x, double y, double z) implements CustomPacketPayload {
        public static final Type<Effect> TYPE = new Type<>(Armory.id("effect"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Effect> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Effect::id, ByteBufCodecs.VAR_INT, Effect::kind,
            ByteBufCodecs.DOUBLE, Effect::x, ByteBufCodecs.DOUBLE, Effect::y,
            ByteBufCodecs.DOUBLE, Effect::z, Effect::new);
        @Override public Type<Effect> type(){return TYPE;}
    }
    public static void registerPayloads() {
        PayloadTypeRegistry.serverboundPlay().register(InspectC2S.TYPE,InspectC2S.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Trail.TYPE,Trail.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Effect.TYPE, Effect.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ReloadC2S.TYPE, ReloadC2S.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SelectorC2S.TYPE, SelectorC2S.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(AimC2S.TYPE, AimC2S.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(FireC2S.TYPE, FireC2S.CODEC);
    }

    private ArmoryNet() {}
}
