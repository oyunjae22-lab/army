package kr.armory.client.mixin;
import kr.armory.client.key.ArmoryKeys;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(Minecraft.class)
public abstract class InputMixin {
    @Inject(method="startAttack",at=@At("HEAD"),cancellable=true)
    private void armory$attack(CallbackInfoReturnable<Boolean> ci){
        if(ArmoryKeys.holdingGun(Minecraft.getInstance())){ArmoryKeys.press();ci.setReturnValue(false);}
    }
    @Inject(method="continueAttack",at=@At("HEAD"),cancellable=true)
    private void armory$hold(boolean down,CallbackInfo ci){if(ArmoryKeys.holdingGun(Minecraft.getInstance()))ci.cancel();}
    @Inject(method="startUseItem",at=@At("HEAD"),cancellable=true)
    private void armory$use(CallbackInfo ci){if(ArmoryKeys.holdingGun(Minecraft.getInstance()))ci.cancel();}
}
