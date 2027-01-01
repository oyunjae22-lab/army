package kr.armory.client.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.*;
import net.minecraft.client.player.LocalPlayer;
import kr.armory.item.GunItem;
import kr.armory.client.RifleView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ItemInHandRenderer.class)
public abstract class HandsMixin {
    @Inject(method="renderHandsWithItems",at=@At("HEAD"),cancellable=true)
    private void armory$hands(float partial,PoseStack ps,SubmitNodeCollector nodes,LocalPlayer p,int light,CallbackInfo ci){
        if(!GunItem.isGun(p.getMainHandItem())||p.isSpectator())return;
        RifleView.first(ps,nodes,p,light);ci.cancel();
    }
}
