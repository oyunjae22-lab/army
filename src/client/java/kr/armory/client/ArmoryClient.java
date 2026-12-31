package kr.armory.client;

import kr.armory.client.key.ArmoryKeys;
import net.fabricmc.api.ClientModInitializer;

public final class ArmoryClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ArmoryKeys.register();
    }
}
