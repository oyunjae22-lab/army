package kr.armory.client.mixin;

import kr.armory.client.key.ArmoryKeys;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 조준할 때 화면 확대. */
@Mixin(Camera.class)
public abstract class GameRendererMixin {

    /** 작을수록 더 크게 확대된다. */
    private static final float AIM_ZOOM = 0.75F;

    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void armory$aimZoom(float partialTick, CallbackInfoReturnable<Float> cir) {
        if (ArmoryKeys.aiming && ArmoryKeys.holdingGun(Minecraft.getInstance())) {
            cir.setReturnValue(cir.getReturnValueF() * AIM_ZOOM);
        }
    }
}
