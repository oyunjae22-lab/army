package kr.armory.client.key;

import com.mojang.blaze3d.platform.InputConstants;
import kr.armory.Armory;
import kr.armory.client.Handling;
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

/**
 * 재장전 R, 조정간 B 를 전용 키로 등록한다.
 * 플러그인 시절처럼 '주 손 바꾸기 / 아이템 버리기' 키를 빼앗지 않는다.
 */
public final class ArmoryKeys {

    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Armory.id("armory"));

    public static KeyMapping reload;
    public static KeyMapping selector;

    /** 조준은 토글. 화면 처리를 위해 클라이언트에서도 상태를 들고 있는다. */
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

    private static int heartbeat; private static long pressR=-1;
    private static boolean using;
    private static ItemStack last=ItemStack.EMPTY;
    public static void press(){
        if(!Handling.busy()&&!triggerHeld){triggerHeld=true;ClientPlayNetworking.send(new ArmoryNet.FireC2S(true));}
    }
    public static void aim(){
        if(!aiming&&Handling.busy())return;aiming=!aiming;ClientPlayNetworking.send(new ArmoryNet.AimC2S(aiming));
    }
    private static void tick(Minecraft mc){
        Handling.tick(mc);if(mc.player==null){pressR=-1;last=ItemStack.EMPTY;using=aiming=triggerHeld=false;kr.armory.client.RifleView.reset();return;}
        ItemStack stack=gunStack(mc);
        if(stack.getItem()!=last.getItem() || mc.screen!=null || stack.isEmpty()){
            pressR=-1;if(aiming)aim();
            if(triggerHeld)ClientPlayNetworking.send(new ArmoryNet.FireC2S(false));
            triggerHeld=false;
        }
        last=stack;
        boolean ready=mc.screen==null&&!stack.isEmpty()&&!Handling.busy();
        boolean use=ready&&mc.options.keyUse.isDown();if(use&&!using)aim();using=use;
        while(reload.consumeClick())if(ready&&pressR<0)pressR=System.nanoTime();
        if(!ready)pressR=-1;
        if(pressR>=0){boolean check=System.nanoTime()-pressR>=1300000000L;
            if(check||!reload.isDown()){
                if(aiming)aim();pressR=-1;
                if(check)ClientPlayNetworking.send(new ArmoryNet.InspectC2S());
                else ClientPlayNetworking.send(new ArmoryNet.ReloadC2S());
            }
        }
        while(selector.consumeClick())if(ready)ClientPlayNetworking.send(new ArmoryNet.SelectorC2S());
        if(ready&&mc.options.keyAttack.isDown()){
            press();if(state(mc).mode()==FireMode.AUTO&&++heartbeat%3==0)ClientPlayNetworking.send(new ArmoryNet.FireC2S(true));
        }else if(triggerHeld){triggerHeld=false;ClientPlayNetworking.send(new ArmoryNet.FireC2S(false));}
    }
    private ArmoryKeys(){}
}
