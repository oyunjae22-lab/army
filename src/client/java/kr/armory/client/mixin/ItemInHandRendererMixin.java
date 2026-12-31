package kr.armory.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import kr.armory.client.key.ArmoryKeys;
import kr.armory.client.render.GunHandRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1인칭에서 총을 들면 바닐라 손 연출 대신
 * "플레이어 본인 스킨의 팔 + 총"을 직접 그린다.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {

    @Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void armory$renderGunHands(float partialTick, PoseStack poseStack,
                                       SubmitNodeCollector collector,
                                       LocalPlayer player, int light, CallbackInfo ci) {
        ItemStack gun = ArmoryKeys.gunStack(Minecraft.getInstance());
        if (gun.isEmpty()) return;

        GunHandRenderer.renderFirstPerson(partialTick, poseStack, collector, player, gun, light);
        ci.cancel();
    }
}
