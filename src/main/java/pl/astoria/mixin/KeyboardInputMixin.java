package pl.astoria.mixin;

import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.astoria.AstoriaClient;

@Mixin(KeyboardInput.class)
public class KeyboardInputMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void astoria$freecamInput(boolean slowDown, float factor, CallbackInfo ci) {
        if (AstoriaClient.modules != null && AstoriaClient.modules.freecam.enabled) {
            Input in = (Input) (Object) this;
            in.movementForward = 0;
            in.movementSideways = 0;
            in.jumping = false;
            in.sneaking = false;
        }
    }
}
