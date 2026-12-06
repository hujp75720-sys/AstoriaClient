package pl.astoria.module;

import net.minecraft.block.BlockState;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class AutoDrip extends Module {
    private int cd = 0;

    public AutoDrip() {
        super("AutoDrip", "Automatycznie spuszcza dripstone spod klap", "Combat");
        nums.put("Zasieg", 4.5);
        nums.put("Bloki na tick", 2.0);
        nums.put("Opoznienie", 1.0);
    }

    private int findDripSlot(MinecraftClient mc) {
        if (mc.player == null) return -1;
        var inv = mc.player.getInventory();
        for (int i = 0; i < 9; i++) {
            if (!inv.getStack(i).isEmpty() && inv.getStack(i).getItem() == Items.POINTED_DRIPSTONE) {
                return i;
            }
        }
        return -1;
    }

    private void faceVec(MinecraftClient mc, Vec3d target) {
        if (mc.player == null) return;
        Vec3d eye = mc.player.getEyePos();
        double dx = target.x - eye.x;
        double dy = target.y - eye.y;
        double dz = target.z - eye.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);

        float yaw = (float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
        float pitch = (float) -(MathHelper.atan2(dy, horiz) * (180.0 / Math.PI));

        mc.player.setYaw(MathHelper.wrapDegrees(yaw));
        mc.player.setPitch(MathHelper.clamp(pitch, -90.0f, 90.0f));
    }

    private List<BlockPos> findTrapdoorSupportTargets(MinecraftClient mc) {
        List<BlockPos> targets = new ArrayList<>();
        if (mc.player == null || mc.world == null) return targets;

        int r = (int) Math.ceil(num("Zasieg"));
        BlockPos origin = mc.player.getBlockPos();
        double maxDist = num("Zasieg");

        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos trapPos = origin.add(dx, dy, dz);
                    BlockState state = mc.world.getBlockState(trapPos);
                    if (!(state.getBlock() instanceof TrapdoorBlock)) continue;

                    BlockPos belowPos = trapPos.down();
                    if (!mc.world.getBlockState(belowPos).isReplaceable()) continue;

                    Vec3d belowCenter = Vec3d.ofCenter(belowPos);
                    if (mc.player.getEyePos().distanceTo(belowCenter) <= maxDist) {
                        targets.add(trapPos);
                    }
                }
            }
        }

        targets.sort(Comparator.comparingDouble(
                pos -> mc.player.getEyePos().squaredDistanceTo(Vec3d.of(pos).add(0.5, 0.0, 0.5))
        ));
        return targets;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null) return;

        if (cd > 0) {
            cd--;
            return;
        }

        int slot = findDripSlot(mc);
        if (slot < 0) return;

        List<BlockPos> trapdoors = findTrapdoorSupportTargets(mc);
        if (trapdoors.isEmpty()) return;

        int prevSlot = mc.player.getInventory().selectedSlot;
        int maxPerTick = Math.max(1, (int) num("Bloki na tick"));
        int placed = 0;

        if (prevSlot != slot) {
            mc.player.getInventory().selectedSlot = slot;
            if (mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
            }
        }

        for (BlockPos trapPos : trapdoors) {
            if (placed >= maxPerTick) break;

            BlockPos belowPos = trapPos.down();
            if (!mc.world.getBlockState(belowPos).isReplaceable()) continue;

            // Punkt na spodniej ścianie klapy (kierunek w dół: Direction.DOWN)
            Vec3d hitPos = new Vec3d(trapPos.getX() + 0.5, trapPos.getY(), trapPos.getZ() + 0.5);

            faceVec(mc, hitPos);
            mc.interactionManager.interactBlock(
                    mc.player,
                    Hand.MAIN_HAND,
                    new BlockHitResult(hitPos, Direction.DOWN, trapPos, false)
            );
            mc.player.swingHand(Hand.MAIN_HAND);
            placed++;
        }

        if (mc.player.getInventory().selectedSlot != prevSlot) {
            mc.player.getInventory().selectedSlot = prevSlot;
            if (mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(prevSlot));
            }
        }

        cd = Math.max(0, (int) num("Opoznienie"));
    }
}