package kr.armory.client.mixin;

import kr.armory.client.key.ArmoryKeys;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 총을 들면 바닐라 십자선을 지운다 — 가늠좌로만 조준하게 하기 위해서. */
@Mixin(Gui.class)
public abstract class GuiMixin {

    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    private void armory$hideCrosshair(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        if (ArmoryKeys.holdingGun(Minecraft.getInstance())) {
            ci.cancel();
        }
    }
}
