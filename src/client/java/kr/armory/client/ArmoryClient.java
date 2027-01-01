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
        EmbeddedRounds.register();
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(kr.armory.net.ArmoryNet.Trail.TYPE,(fx,ctx)->EmbeddedRounds.trail(fx));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(kr.armory.net.ArmoryNet.Effect.TYPE,(fx,ctx)->RifleView.effect(fx));

        // 총을 들면 십자선을 그리지 않는다.
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (graphics, delta) -> {
            if (!ArmoryKeys.holdingGun(Minecraft.getInstance())) {
                vanilla.extractRenderState(graphics, delta);
            }else if(!ArmoryKeys.aiming&&Minecraft.getInstance().options.getCameraType().isFirstPerson()){
                var window=Minecraft.getInstance().getWindow();int x=window.getGuiScaledWidth()/2,y=window.getGuiScaledHeight()/2;
                graphics.fill(x-1,y-1,x+1,y+1,0xddffffff);
            }
        });
    }
}
