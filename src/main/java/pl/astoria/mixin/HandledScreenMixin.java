package pl.astoria.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.astoria.module.AutoRynek;

@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin {

    @Shadow
    protected Slot focusedSlot;

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void onMiddleClick(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        // button == 2 → środkowy przycisk (scroll)
        if (button == 2 && this.focusedSlot != null && this.focusedSlot.hasStack()) {
            MinecraftClient mc = MinecraftClient.getInstance();
            AutoRynek.handleMiddleClick(mc, this.focusedSlot);
            cir.setReturnValue(true); // blokujemy normalne zachowanie
        }
    }
}