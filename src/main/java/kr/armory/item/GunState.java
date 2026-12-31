package kr.armory.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * 총 한 자루의 상태. 아이템 컴포넌트로 저장되므로 재접속·아이템 이동에도 유지된다.
 * (플러그인에서는 PersistentDataContainer 에 넣던 값)
 */
public record GunState(int ammo, FireMode mode, boolean aiming) {

    public static final GunState EMPTY = new GunState(0, FireMode.SAFE, false);

    public static final Codec<GunState> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("ammo").forGetter(GunState::ammo),
            Codec.INT.fieldOf("mode").xmap(GunState::modeOf, FireMode::ordinal).forGetter(GunState::mode),
            Codec.BOOL.optionalFieldOf("aiming", false).forGetter(GunState::aiming)
    ).apply(i, GunState::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, GunState> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, GunState::ammo,
            ByteBufCodecs.VAR_INT.map(GunState::modeOf, FireMode::ordinal), GunState::mode,
            ByteBufCodecs.BOOL, GunState::aiming,
            GunState::new);

    private static FireMode modeOf(int ordinal) {
        FireMode[] all = FireMode.values();
        return all[Math.floorMod(ordinal, all.length)];
    }

    public GunState withAmmo(int v)        { return new GunState(v, mode, aiming); }
    public GunState withMode(FireMode m)   { return new GunState(ammo, m, aiming); }
    public GunState withAiming(boolean a)  { return new GunState(ammo, mode, a); }
}
