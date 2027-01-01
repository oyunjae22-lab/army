package kr.armory.client.mixin;

import kr.armory.client.key.ArmoryKeys;
import kr.armory.item.GunItem;
import kr.armory.item.GunType;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 조준(ADS) 중에는 시야를 좁혀 확대한다. 플러그인 config 의 zoom 과 같은 역할. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void armory$aimZoom(Camera camera, float partialTick, boolean useFovSetting,
                                CallbackInfoReturnable<Float> cir) {
        if (!ArmoryKeys.aiming) return;
        ItemStack stack = ArmoryKeys.gunStack(Minecraft.getInstance());
        if (stack.isEmpty()) return;
        GunType type = ((GunItem) stack.getItem()).type;
        cir.setReturnValue(cir.getReturnValue() * (1.0F - type.zoom));
    }
}
