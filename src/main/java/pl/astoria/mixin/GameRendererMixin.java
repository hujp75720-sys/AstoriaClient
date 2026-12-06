package pl.astoria.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.astoria.AstoriaClient;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void astoria$fov(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Double> cir) {
        if (AstoriaClient.modules == null || !AstoriaClient.modules.fov.enabled) return;
        double base = MinecraftClient.getInstance().options.getFov().getValue();
        cir.setReturnValue(cir.getReturnValue() + (AstoriaClient.modules.fov.num("FOV") - base));
    }
}
