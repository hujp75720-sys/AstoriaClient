package pl.astoria.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.astoria.AstoriaClient;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    private static boolean astoria$hide(Entity e) {
        return AstoriaClient.modules != null && AstoriaClient.modules.nameTags.enabled
                && e instanceof PlayerEntity && e != MinecraftClient.getInstance().player;
    }

    @Inject(method = "hasLabel", at = @At("HEAD"), cancellable = true)
    private void astoria$has(Entity e, CallbackInfoReturnable<Boolean> cir) {
        if (astoria$hide(e)) cir.setReturnValue(false);
    }

    @Inject(method = "renderLabelIfPresent", at = @At("HEAD"), cancellable = true)
    private void astoria$label(Entity e, Text text, MatrixStack m, VertexConsumerProvider v, int l, CallbackInfo ci) {
        if (astoria$hide(e)) ci.cancel();
    }
}
