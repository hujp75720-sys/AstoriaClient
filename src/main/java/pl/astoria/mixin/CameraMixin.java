package pl.astoria.mixin;

import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.astoria.AstoriaClient;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow protected abstract void setPos(double x, double y, double z);
    @Shadow private boolean thirdPerson;

    @Inject(method = "update", at = @At("TAIL"))
    private void astoria$freecam(BlockView area, Entity focused, boolean third, boolean inverse, float delta, CallbackInfo ci) {
        if (AstoriaClient.modules != null && AstoriaClient.modules.freecam.enabled) {
            Vec3d p = AstoriaClient.modules.freecam.pos(delta);
            setPos(p.x, p.y, p.z);
            thirdPerson = true;
        }
    }
}
