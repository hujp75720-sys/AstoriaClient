package pl.astoria.module;

import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public class AutoDrip extends Module {
    public AutoDrip() {
        super("AutoDrip", "Dripstone nad glowa najblizszego gracza", "Utility");
        nums.put("Zasieg", 4.5);
        nums.put("Wysokosc", 6.0);
    }

    private int slot(MinecraftClient mc) {
        var inv = mc.player.getInventory();
        for (int i = 0; i < 9; i++) if (inv.getStack(i).getItem() == Items.POINTED_DRIPSTONE) return i;
        return -1;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.currentScreen != null) return;
        PlayerEntity t = null;
        double bd = Double.MAX_VALUE;
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof PlayerEntity p) || p == mc.player || !p.isAlive()) continue;
            double d = mc.player.distanceTo(p);
            if (d <= num("Zasieg") + 4 && d < bd) { bd = d; t = p; }
        }
        if (t == null) return;
        int s = slot(mc);
        if (s < 0) return;
        BlockPos base = t.getBlockPos();
        for (int dy = 3; dy <= 3 + (int) num("Wysokosc"); dy++) {
            BlockPos ceil = base.up(dy);
            if (mc.world.getBlockState(ceil).isReplaceable()) continue;
            BlockPos q = ceil.down();
            if (!mc.world.getBlockState(q).isReplaceable()) return;
            if (mc.player.getEyePos().distanceTo(Vec3d.ofCenter(q)) > num("Zasieg")) return;
            int prev = mc.player.getInventory().selectedSlot;
            mc.player.getInventory().selectedSlot = s;
            Vec3d hit = Vec3d.ofCenter(ceil).add(0, -0.5, 0);
            mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, new BlockHitResult(hit, Direction.DOWN, ceil, false));
            mc.player.swingHand(Hand.MAIN_HAND);
            mc.player.getInventory().selectedSlot = prev;
            return;
        }
    }
}
