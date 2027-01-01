package kr.armory.client.mixin;

import kr.armory.client.key.ArmoryKeys;
import kr.armory.item.GunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 조준 중에는 시야를 좁혀 확대한다. */
@Mixin(AbstractClientPlayer.class)
public abstract class AimZoomMixin {

    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void armory$aimZoom(CallbackInfoReturnable<Float> cir) {
        if (!ArmoryKeys.aiming) return;
        ItemStack stack = ArmoryKeys.gunStack(Minecraft.getInstance());
        if (stack.isEmpty()) return;
        cir.setReturnValue(cir.getReturnValue() * (1.0F - ((GunItem) stack.getItem()).type.zoom));
    }
}
