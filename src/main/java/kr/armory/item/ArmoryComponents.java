package kr.armory.item;

import kr.armory.Armory;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ArmoryComponents {

    public static final DataComponentType<GunState> GUN_STATE =
            DataComponentType.<GunState>builder()
                    .persistent(GunState.CODEC)
                    .networkSynchronized(GunState.STREAM_CODEC)
                    .build();

    public static void init() {
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Armory.id("gun_state"), GUN_STATE);
    }

    private ArmoryComponents() {}
}
