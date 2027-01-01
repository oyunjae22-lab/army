package kr.armory;

import kr.armory.item.GunType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/** 총기별 커스텀 소리. 파일은 assets/armory/sounds/<총>_<종류>.ogg */
public final class ArmorySounds {
    public static SoundEvent get(GunType type, String kind) {
        return BuiltInRegistries.SOUND_EVENT.getValue(Armory.id(type.key + "." + kind));
    }

    public static void register() {
        for (GunType type : GunType.values()) {
            for (String kind : new String[] { "shot", "selector", "dry", "reload", "pass" }) {
                var id = Armory.id(type.key + "." + kind);
                Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
            }
        }
    }

    private ArmorySounds() {}
}
