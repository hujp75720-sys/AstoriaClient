package pl.astoria.mixin;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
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

    @Inject(method = "getFluidState", at = @At("HEAD"), cancellable = true)
    private void astoria$xrayFluid(CallbackInfoReturnable<FluidState> cir) {
        if (AstoriaClient.modules == null || !AstoriaClient.modules.xray.enabled) return;
        if (!Thread.currentThread().getName().startsWith("Chunk Render")) return;
        Block b = getBlock();
        if ((b == Blocks.WATER && AstoriaClient.modules.xray.num("Woda") <= 0)
                || (b == Blocks.LAVA && AstoriaClient.modules.xray.num("Lawa") <= 0))
            cir.setReturnValue(Fluids.EMPTY.getDefaultState());
    }
}
