package kr.armory.client.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.*;
import kr.armory.item.GunItem;
import kr.armory.client.RifleView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ItemInHandLayer.class)
public abstract class LayerMixin {
    @Inject(method="submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ArmedEntityRenderState;FF)V",at=@At("HEAD"),cancellable=true)
    private void armory$third(PoseStack ps,SubmitNodeCollector nodes,int light,ArmedEntityRenderState s,float yaw,float pitch,CallbackInfo ci){
        if(s instanceof AvatarRenderState a && GunItem.isGun(a.getMainHandItemStack())){
            RifleView.third(ps,nodes,a,light,yaw,pitch);ci.cancel();
        }
    }
}
