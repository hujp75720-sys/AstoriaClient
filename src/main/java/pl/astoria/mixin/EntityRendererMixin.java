package pl.astoria.mixin;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.astoria.AstoriaClient;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @Unique private static boolean astoria$busy = false;

    @Shadow protected abstract void renderLabelIfPresent(Entity e, Text t, MatrixStack m, VertexConsumerProvider v, int l);

    @Inject(method = "hasLabel", at = @At("HEAD"), cancellable = true)
    private void astoria$has(Entity e, CallbackInfoReturnable<Boolean> cir) {
        if (AstoriaClient.modules != null && AstoriaClient.modules.nameTags.enabled
                && e instanceof PlayerEntity && e != MinecraftClient.getInstance().player) cir.setReturnValue(true);
    }

    @Inject(method = "renderLabelIfPresent", at = @At("HEAD"), cancellable = true)
    private void astoria$label(Entity e, Text text, MatrixStack m, VertexConsumerProvider v, int l, CallbackInfo ci) {
        if (astoria$busy || AstoriaClient.modules == null || !AstoriaClient.modules.nameTags.enabled) return;
        if (!(e instanceof PlayerEntity p) || e == MinecraftClient.getInstance().player) return;
        float hp = p.getHealth() + p.getAbsorptionAmount();
        Formatting c = hp > 14 ? Formatting.GREEN : hp > 7 ? Formatting.YELLOW : Formatting.RED;
        Text out = Text.literal("").append(p.getName()).append(Text.literal(" " + (int) Math.ceil(hp) + "\u2764").formatted(c));
        if (AstoriaClient.modules.nameTags.num("Pokaz dystans") > 0)
            out = out.copy().append(Text.literal(" " + (int) p.distanceTo(MinecraftClient.getInstance().player) + "m").formatted(Formatting.GRAY));
        astoria$busy = true;
        renderLabelIfPresent(e, out, m, v, l);
        astoria$busy = false;
        ci.cancel();
    }
}
