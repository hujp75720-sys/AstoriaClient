package pl.astoria.mixin;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.astoria.AstoriaClient;

@Mixin(AbstractBlock.AbstractBlockState.class)
public abstract class BlockStateMixin {
    @Shadow public abstract Block getBlock();

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void astoria$xrayHide(CallbackInfoReturnable<BlockRenderType> cir) {
        if (AstoriaClient.modules != null && AstoriaClient.modules.xray.enabled
                && !AstoriaClient.modules.xray.visible(getBlock()))
            cir.setReturnValue(BlockRenderType.INVISIBLE);
    }
}
