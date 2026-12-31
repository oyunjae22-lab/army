package kr.armory.net;

import kr.armory.Armory;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class ArmoryNet {

    /** 재장전 (R). */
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

    public static void registerPayloads() {
        PayloadTypeRegistry.playC2S().register(ReloadC2S.TYPE, ReloadC2S.CODEC);
        PayloadTypeRegistry.playC2S().register(SelectorC2S.TYPE, SelectorC2S.CODEC);
        PayloadTypeRegistry.playC2S().register(AimC2S.TYPE, AimC2S.CODEC);
        PayloadTypeRegistry.playC2S().register(FireC2S.TYPE, FireC2S.CODEC);
    }

    private ArmoryNet() {}
}
