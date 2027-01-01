package kr.armory.client.key;

import com.mojang.blaze3d.platform.InputConstants;
import kr.armory.item.FireMode;
import kr.armory.item.GunItem;
import kr.armory.item.GunState;
import kr.armory.net.ArmoryNet;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/**
 * 재장전 R, 조정간 B 를 전용 키로 등록한다.
 * 플러그인 시절처럼 '주 손 바꾸기 / 아이템 버리기' 키를 빼앗지 않는다.
 */
public final class ArmoryKeys {

    private static final String CATEGORY = "category.armory";

    public static KeyMapping reload;
    public static KeyMapping selector;

    /** 조준은 토글. 화면 처리를 위해 클라이언트에서도 상태를 들고 있는다. */
    public static boolean aiming = false;

    private static boolean triggerHeld = false;

    public static void register() {
        reload = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.armory.reload", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY));
        selector = KeyBindingHelper.registerKeyBinding(new KeyMapping(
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
            // 키 입력이 쌓여 있으면 비워 둔다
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

        // 좌클릭 유지: 발사. 연발 간격은 서버가 제한한다.
        boolean down = mc.screen == null && mc.options.keyAttack.isDown();
        // 연발만 누르고 있는 동안 반복, 단발·점사는 누른 순간 한 번만
        if (down && (!triggerHeld || state(mc).mode() == FireMode.AUTO)) {
            ClientPlayNetworking.send(new ArmoryNet.FireC2S(true));
        }
        triggerHeld = down;
    }

    private ArmoryKeys() {}
}
