package pl.astoria.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

public class AutoHouse extends Module {
    private int cd = 0;
    public AutoHouse() {
        super("AutoDomek", "Zamyka najblizszego gracza w domku", "Utility");
        usesBlocks = true;
        nums.put("Zasieg", 4.5);
        nums.put("Bloki na tick", 1.0);
        nums.put("Opoznienie", 3.0);
        blocks.add("minecraft:obsidian");
    }

    private int slotFor() {
        var inv = MinecraftClient.getInstance().player.getInventory();
        for (String id : blocks) {
            Item item = Registries.ITEM.get(new Identifier(id));
            for (int i = 0; i < 9; i++) if (inv.getStack(i).getItem() == item && !inv.getStack(i).isEmpty()) return i;
        }
        return -1;
    }

    private PlayerEntity target(MinecraftClient mc) {
        PlayerEntity best = null;
        double bd = Double.MAX_VALUE;
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof PlayerEntity p) || p == mc.player || !p.isAlive()) continue;
            if (pl.astoria.Friends.is(p.getName().getString())) continue;
            double d = mc.player.distanceTo(p);
            if (d <= num("Zasieg") + 2 && d < bd) { bd = d; best = p; }
        }
        return best;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.currentScreen != null) return;
        if (cd > 0) { cd--; return; }
        PlayerEntity t = target(mc);
        if (t == null) return;
        BlockPos base = t.getBlockPos();
        List<BlockPos> todo = new ArrayList<>();
        for (int dy = 0; dy <= 2; dy++)
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    boolean wall = Math.abs(dx) == 1 || Math.abs(dz) == 1;
                    if (dy < 2 && !wall) continue;
                    BlockPos p = base.add(dx, dy, dz);
                    if (!mc.world.getBlockState(p).isReplaceable()) continue;
                    if (mc.player.getEyePos().distanceTo(Vec3d.ofCenter(p)) > num("Zasieg")) continue;
                    todo.add(p);
                }
        if (todo.isEmpty()) return;
        int slot = slotFor();
        if (slot < 0) return;
        int prev = mc.player.getInventory().selectedSlot;
        mc.player.getInventory().selectedSlot = slot;
        int placed = 0;
        for (BlockPos p : todo) {
            if (placed >= (int) num("Bloki na tick")) break;
            for (Direction d : Direction.values()) {
                BlockPos n = p.offset(d);
                if (mc.world.getBlockState(n).isReplaceable()) continue;
                Vec3d hit = Vec3d.ofCenter(n).add(Vec3d.of(d.getOpposite().getVector()).multiply(0.5));
                mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                        new BlockHitResult(hit, d.getOpposite(), n, false));
                mc.player.swingHand(Hand.MAIN_HAND);
                placed++;
                break;
            }
        }
        mc.player.getInventory().selectedSlot = prev;
        cd = (int) num("Opoznienie");
    }
}
