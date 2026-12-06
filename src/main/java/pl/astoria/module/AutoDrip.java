package pl.astoria.module;

import net.minecraft.block.TrapdoorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

public class AutoDrip extends Module {
    private int cd = 0;

    public AutoDrip() {
        super("AutoDrip", "Dripstone na klapie przed Toba", "Utility");
        nums.put("Opoznienie", 2.0);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (cd > 0) { cd--; return; }
        if (mc.currentScreen != null) return;
        if (mc.player.getMainHandStack().getItem() != Items.POINTED_DRIPSTONE) return;
        if (!(mc.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        if (!(mc.world.getBlockState(hit.getBlockPos()).getBlock() instanceof TrapdoorBlock)) return;
        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit);
        mc.player.swingHand(Hand.MAIN_HAND);
        cd = (int) Math.max(1, num("Opoznienie"));
    }
}
