package kr.armory.client.key;

import com.mojang.blaze3d.platform.InputConstants;
import kr.armory.Armory;
import kr.armory.item.FireMode;
import kr.armory.item.GunItem;
import kr.armory.item.GunState;
import kr.armory.net.ArmoryNet;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public final class ArmoryKeys {

    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Armory.id("armory"));

    public static KeyMapping reload;
    public static KeyMapping selector;
    public static boolean aiming = false;
    private static boolean triggerHeld = false;

    public static void register() {
        reload = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.armory.reload", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY));
        selector = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.armory.selector", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(ArmoryKeys::tick);
    }

    public static ItemStack gunStack(Minecraft mc) {
        if (mc.player == null) return ItemStack.EMPTY;
        ItemStack s = mc.player.getItemInHand(InteractionHand.MAIN_HAND);
        return GunItem.isGun(s) ? s : ItemStack.EMPTY;
    }

    public static boolean holdingGun(Minecraft mc) {
        return !gunStack(mc).isEmpty();
    }

    public static GunState state(Minecraft mc) {
        ItemStack s = gunStack(mc);
        return s.isEmpty() ? GunState.EMPTY : GunItem.state(s);
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null) return;

        if (!holdingGun(mc)) {
            if (aiming) {
                aiming = false;
                ClientPlayNetworking.send(new ArmoryNet.AimC2S(false));
            }
            while (reload.consumeClick()) { }
            while (selector.consumeClick()) { }
            return;
        }

        while (reload.consumeClick()) {
            ClientPlayNetworking.send(new ArmoryNet.ReloadC2S());
        }
        while (selector.consumeClick()) {
            ClientPlayNetworking.send(new ArmoryNet.SelectorC2S());
        }

        // 우클릭: 조준 켜기 / 끄기
        while (mc.options.keyUse.consumeClick()) {
            aiming = !aiming;
            ClientPlayNetworking.send(new ArmoryNet.AimC2S(aiming));
        }

        // 좌클릭: 발사
        boolean down = mc.screen == null && mc.options.keyAttack.isDown();
        if (down && (!triggerHeld || state(mc).mode() == FireMode.AUTO)) {
            ClientPlayNetworking.send(new ArmoryNet.FireC2S(true));
        }
        triggerHeld = down;
    }

    private ArmoryKeys() {}
}
