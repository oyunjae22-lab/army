package kr.armory.client.mixin;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import kr.armory.item.GunItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(PlayerModel.class)
public abstract class PoseMixin {
    @Inject(method="setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V",at=@At("TAIL"))
    private void armory$pose(AvatarRenderState s,CallbackInfo ci){
        if(kr.armory.client.Handling.pose((PlayerModel)(Object)this,s.id))return;
        if(!GunItem.isGun(s.getMainHandItemStack()))return;
        PlayerModel m=(PlayerModel)(Object)this;
        boolean right=s.mainArm==HumanoidArm.RIGHT;
        var a=right?m.rightArm:m.leftArm;var b=right?m.leftArm:m.rightArm;
        var gun=((GunItem)s.getMainHandItemStack().getItem()).type;
        boolean ak=gun==kr.armory.item.GunType.AK12;
        float sign=right?1:-1;
        reach(a,m,sign,ak?8.4f:7.2f,ak?10.2f:9.2f,s.isCrouching);
        if(kr.armory.client.Handling.one(s.id)){m.leftArm.xRot=0;m.leftArm.yRot=0;m.rightArm.xRot=-1.1f;return;}
        reach(b,m,sign,ak?11.4f:11.6f,-9f,s.isCrouching);
    }
    private static void reach(net.minecraft.client.model.geom.ModelPart arm,PlayerModel model,float sign,float y,float z,boolean crouching){
        var target=new org.joml.Vector3f(-sign*.085f,(13-y)*.018f,-.09f+(z-28)*.018f)
            .rotateX(model.head.xRot).rotateY(model.head.yRot).add(0,crouching?.28f:.10f,0).mul(16f);
        target.sub(arm.x,arm.y,arm.z);
        float flat=(float)Math.hypot(target.x,target.z);
        arm.xRot=-(float)Math.atan2(flat,target.y);
        arm.yRot=(float)Math.atan2(-target.x,-target.z);
        arm.zRot=0;
        arm.yScale=Math.clamp(target.length()/9.5f,.78f,1.42f);
    }
}
