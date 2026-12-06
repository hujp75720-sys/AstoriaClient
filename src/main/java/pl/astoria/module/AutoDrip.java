package pl.astoria.module;

import net.minecraft.block.TrapdoorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.text.Text;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public class AutoDrip extends Module {
    private int phase = 0, timer = 0, prevSlot = 0;
    private BlockHitResult trapHit;
    private BlockPos trap;

    public AutoDrip() {
        super("AutoDrip", "Dripstone pod klapa przed Toba", "Utility");
        nums.put("Opoznienie", 2.0);
    }

    private int slot(MinecraftClient mc, Item item) {
        var inv = mc.player.getInventory();
        for (int i = 0; i < 9; i++) if (inv.getStack(i).getItem() == item) return i;
        return -1;
    }

    @Override
    public void onDisable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options != null) mc.options.sneakKey.setPressed(false);
        phase = 0; timer = 0;
    }

    private void place(MinecraftClient mc, BlockPos against) {
        Vec3d hit = Vec3d.ofCenter(against).add(0, -0.5, 0);
        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, new BlockHitResult(hit, Direction.DOWN, against, false));
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.currentScreen != null) return;
        if (timer > 0) { timer--; return; }
        switch (phase) {
            case 0 -> {
                Item held = mc.player.getMainHandStack().getItem();
                if (held != Items.POINTED_DRIPSTONE && held != Items.DRIPSTONE_BLOCK) return;
                if (!(mc.crosshairTarget instanceof BlockHitResult h) || h.getType() != HitResult.Type.BLOCK
                        || !(mc.world.getBlockState(h.getBlockPos()).getBlock() instanceof TrapdoorBlock)) {
                    mc.inGameHud.setOverlayMessage(Text.literal("AutoDrip: celuj w klape"), false);
                    return;
                }
                if (slot(mc, Items.POINTED_DRIPSTONE) < 0) return;
                trapHit = h;
                trap = h.getBlockPos();
                prevSlot = mc.player.getInventory().selectedSlot;
                mc.options.sneakKey.setPressed(true);
                phase = 1; timer = 1;
            }
            case 1 -> {
                int bs = slot(mc, Items.DRIPSTONE_BLOCK);
                if (bs >= 0 && mc.world.getBlockState(trap.down()).isReplaceable()) {
                    mc.player.getInventory().selectedSlot = bs;
                    place(mc, trap);
                }
                phase = 2; timer = 1;
            }
            case 2 -> {
                BlockPos below = trap.down();
                // jest blok pod klapa -> dripstone pod nim, w przeciwnym razie bezposrednio pod klapa
                BlockPos against = mc.world.getBlockState(below).isReplaceable() ? trap : below;
                mc.player.getInventory().selectedSlot = slot(mc, Items.POINTED_DRIPSTONE);
                place(mc, against);
                phase = 3; timer = 1;
            }
            case 3 -> {
                mc.options.sneakKey.setPressed(false);
                mc.player.getInventory().selectedSlot = prevSlot;
                phase = 4; timer = 1;
            }
            case 4 -> {
                mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, trapHit);
                mc.player.swingHand(Hand.MAIN_HAND);
                phase = 0; timer = (int) Math.max(1, num("Opoznienie"));
            }
        }
    }
}
