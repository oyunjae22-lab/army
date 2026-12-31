package kr.armory.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import kr.armory.client.key.ArmoryKeys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

/**
 * 1인칭 총기 + 본인 스킨 팔 렌더링.
 *
 * 플러그인에서는 플레이어마다 리소스팩(SkinPacks)을 만들어 HTTP 로 보내 팔 텍스처를 바꿨지만,
 * 모드에서는 클라이언트가 자기 스킨 텍스처를 이미 알고 있으므로 리소스팩이 필요 없다.
 */
public final class GunHandRenderer {

    /** 허리 자세 / 조준 자세에서의 총 위치 (x, y, z). */
    private static final float[] GUN_HIP = { 0.36F, -0.40F, -0.70F };
    private static final float[] GUN_AIM = { 0.00F, -0.19F, -0.52F };

    /** 조준 자세로 넘어가는 보간값. 0 = 허리, 1 = 조준. */
    private static float blend = 0.0F;

    public static void renderFirstPerson(float partialTick, PoseStack pose,
                                         MultiBufferSource.BufferSource buffers,
                                         LocalPlayer player, ItemStack gun, int light) {
        Minecraft mc = Minecraft.getInstance();

        float target = ArmoryKeys.aiming ? 1.0F : 0.0F;
        blend += (target - blend) * Math.min(1.0F, partialTick * 0.5F + 0.25F);

        float gx = lerp(GUN_HIP[0], GUN_AIM[0]);
        float gy = lerp(GUN_HIP[1], GUN_AIM[1]);
        float gz = lerp(GUN_HIP[2], GUN_AIM[2]);

        // 1) 본인 스킨의 양팔
        renderArm(mc, pose, buffers, player, light, true);
        renderArm(mc, pose, buffers, player, light, false);

        // 2) 총
        pose.pushPose();
        pose.translate(gx, gy, gz);
        pose.mulPose(new Quaternionf().rotateY((float) Math.toRadians(-8.0 * (1.0F - blend))));
        pose.mulPose(new Quaternionf().rotateX((float) Math.toRadians(4.0 * (1.0F - blend))));
        mc.getItemRenderer().renderStatic(player, gun,
                ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, false,
                pose, buffers, player.level(), light, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();

        buffers.endBatch();
    }

    private static float lerp(float hip, float aim) {
        return hip + (aim - hip) * blend;
    }

    /** 플레이어 본인 스킨 텍스처로 팔 하나를 그린다. */
    private static void renderArm(Minecraft mc, PoseStack pose, MultiBufferSource buffers,
                                  AbstractClientPlayer player, int light, boolean right) {
        if (!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) return;

        ResourceLocation skin = player.getSkin().texture();
        PlayerModel model = renderer.getModel();

        pose.pushPose();
        float side = right ? 1.0F : -1.0F;

        float x = right ? 0.34F : -0.30F;
        float y = -0.60F;
        float z = -0.50F;
        if (ArmoryKeys.aiming) {
            x = right ? 0.17F : -0.22F;
            y = -0.52F;
            z = -0.60F;
        }
        pose.translate(x, y, z);
        pose.mulPose(new Quaternionf().rotateX((float) Math.toRadians(-62.0)));
        pose.mulPose(new Quaternionf().rotateY((float) Math.toRadians(side * 12.0)));
        pose.scale(1.0F, 1.0F, 1.0F);

        VertexConsumer consumer = buffers.getBuffer(RenderType.entitySolid(skin));

        model.setAllVisible(false);
        if (right) {
            model.rightArm.visible = true;
            model.rightSleeve.visible = true;
            model.rightArm.resetPose();
            model.rightArm.render(pose, consumer, light, OverlayTexture.NO_OVERLAY);
            model.rightSleeve.render(pose, consumer, light, OverlayTexture.NO_OVERLAY);
        } else {
            model.leftArm.visible = true;
            model.leftSleeve.visible = true;
            model.leftArm.resetPose();
            model.leftArm.render(pose, consumer, light, OverlayTexture.NO_OVERLAY);
            model.leftSleeve.render(pose, consumer, light, OverlayTexture.NO_OVERLAY);
        }
        model.setAllVisible(true);

        pose.popPose();
    }

    private GunHandRenderer() {}
}
