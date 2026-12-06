package pl.astoria.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.astoria.AstoriaClient;

@Mixin(Entity.class)
public class EntityMixin {
    @Inject(method = "getTargetingMargin", at = @At("RETURN"), cancellable = true)
    private void astoria$hitbox(CallbackInfoReturnable<Float> cir) {
        Entity self = (Entity) (Object) this;
        if (AstoriaClient.modules != null && AstoriaClient.modules.hitboxes.enabled
                && self instanceof PlayerEntity && self != MinecraftClient.getInstance().player)
            cir.setReturnValue(cir.getReturnValue() + (float) AstoriaClient.modules.hitboxes.num("Rozmiar"));
    }
}
