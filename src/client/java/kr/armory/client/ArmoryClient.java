package kr.armory.client;

import kr.armory.client.key.ArmoryKeys;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;

public final class ArmoryClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ArmoryKeys.register();

        // 총을 들면 십자선을 그리지 않는다.
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (graphics, delta) -> {
            if (!ArmoryKeys.holdingGun(Minecraft.getInstance())) {
                vanilla.extractRenderState(graphics, delta);
            }
        });
    }
}
