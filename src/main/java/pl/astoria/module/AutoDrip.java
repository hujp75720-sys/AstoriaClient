package pl.astoria.module;

import net.minecraft.block.TrapdoorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

public class AutoDrip extends Module {
    private int phase = 0, timer = 0;
    private BlockHitResult hit;

    public AutoDrip() {
        super("AutoDrip", "Dripstone na klapie przed Toba", "Utility");
        nums.put("Opoznienie", 2.0);
    }

    @Override
    public void onDisable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options != null) mc.options.sneakKey.setPressed(false);
        phase = 0; timer = 0;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.currentScreen != null) return;
        if (timer > 0) { timer--; return; }
        switch (phase) {
            case 0 -> {
                if (mc.player.getMainHandStack().getItem() != Items.POINTED_DRIPSTONE) return;
                if (!(mc.crosshairTarget instanceof BlockHitResult h) || h.getType() != HitResult.Type.BLOCK) return;
                if (!(mc.world.getBlockState(h.getBlockPos()).getBlock() instanceof TrapdoorBlock)) return;
                hit = h;
                mc.options.sneakKey.setPressed(true);
                phase = 1; timer = 1;
            }
            case 1 -> {
                mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit);
                mc.player.swingHand(Hand.MAIN_HAND);
                phase = 2; timer = 1;
            }
            case 2 -> {
                mc.options.sneakKey.setPressed(false);
                phase = 3; timer = 1;
            }
            case 3 -> {
                mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit);
                mc.player.swingHand(Hand.MAIN_HAND);
                phase = 0; timer = (int) Math.max(1, num("Opoznienie"));
            }
        }
    }
}
