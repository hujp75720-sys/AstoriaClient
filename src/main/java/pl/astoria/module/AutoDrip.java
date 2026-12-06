package pl.astoria.module;

import net.minecraft.block.BlockState;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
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
    private int step = 0;
    private BlockPos activeTrap = null;

    public AutoDrip() {
        super("AutoDrip", "Shift-klika klape i szybko ja rozklada zeby spuscic dripy", "Combat");
        nums.put("Zasieg", 4.2);
        nums.put("Opoznienie", 1.0);
    }

    @Override
    public void onDisable() {
        stopSneak(MinecraftClient.getInstance());
        activeTrap = null;
        step = 0;
        super.onDisable();
    }

    private void startSneak(MinecraftClient mc) {
        if (mc.player == null) return;
        mc.player.setSneaking(true);
        if (mc.getNetworkHandler() != null) {
            mc.getNetworkHandler().sendPacket(
                    new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.START_SNEAKING)
            );
        }
    }

    private void stopSneak(MinecraftClient mc) {
        if (mc.player == null) return;
        if (mc.player.isSneaking()) {
            mc.player.setSneaking(false);
        }
        if (mc.getNetworkHandler() != null) {
            mc.getNetworkHandler().sendPacket(
                    new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.STOP_SNEAKING)
            );
        }
    }

    private float[] getRotations(MinecraftClient mc, Vec3d targetVec) {
        Vec3d eye = mc.player.getEyePos();
        double dx = targetVec.x - eye.x;
        double dy = targetVec.y - eye.y;
        double dz = targetVec.z - eye.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);

        float yaw = MathHelper.wrapDegrees((float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f);
        float pitch = MathHelper.clamp((float) -(MathHelper.atan2(dy, horiz) * (180.0 / Math.PI)), -90.0f, 90.0f);
        return new float[]{yaw, pitch};
    }

    private BlockPos findNearestTrapdoor(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return null;
        int r = (int) Math.ceil(num("Zasieg"));
        BlockPos origin = mc.player.getBlockPos();
        double maxDist = num("Zasieg");

        List<BlockPos> found = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos pos = origin.add(dx, dy, dz);
                    BlockState state = mc.world.getBlockState(pos);
                    if (state.getBlock() instanceof TrapdoorBlock) {
                        Vec3d center = Vec3d.ofCenter(pos);
                        if (mc.player.getEyePos().distanceTo(center) <= maxDist) {
                            found.add(pos);
                        }
                    }
                }
            }
        }

        found.sort(Comparator.comparingDouble(
                pos -> mc.player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(pos))
        ));
        return found.isEmpty() ? null : found.get(0);
    }

    private void clickTrapdoor(MinecraftClient mc, BlockPos pos, boolean sneak) {
        Vec3d hit = Vec3d.ofCenter(pos).add(0.0, 0.25, 0.0);
        float[] rot = getRotations(mc, hit);
        mc.player.setYaw(rot[0]);
        mc.player.setPitch(rot[1]);

        if (mc.getNetworkHandler() != null) {
            mc.getNetworkHandler().sendPacket(
                    new PlayerMoveC2SPacket.LookAndOnGround(rot[0], rot[1], mc.player.isOnGround())
            );
        }

        if (sneak) {
            startSneak(mc);
        } else {
            stopSneak(mc);
        }

        mc.interactionManager.interactBlock(
                mc.player,
                Hand.MAIN_HAND,
                new BlockHitResult(hit, Direction.UP, pos, false)
        );
        mc.player.swingHand(Hand.MAIN_HAND);

        if (sneak) {
            stopSneak(mc);
        }
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null) return;

        if (cd > 0) {
            cd--;
            return;
        }

        int delay = Math.max(1, (int) num("Opoznienie"));

        if (activeTrap == null || !(mc.world.getBlockState(activeTrap).getBlock() instanceof TrapdoorBlock)) {
            activeTrap = findNearestTrapdoor(mc);
            step = 0;
        }

        if (activeTrap == null) {
            stopSneak(mc);
            return;
        }

        Vec3d center = Vec3d.ofCenter(activeTrap);
        if (mc.player.getEyePos().distanceTo(center) > num("Zasieg")) {
            activeTrap = findNearestTrapdoor(mc);
            step = 0;
            if (activeTrap == null) {
                stopSneak(mc);
                return;
            }
        }

        if (step == 0) {
            // 1. Shift + kliknięcie na klapę
            clickTrapdoor(mc, activeTrap, true);
            step = 1;
            cd = delay;
        } else {
            // 2. Rozłożenie / otwarcie klapy, żeby spuściło
            clickTrapdoor(mc, activeTrap, false);
            step = 0;
            activeTrap = findNearestTrapdoor(mc);
            cd = delay;
        }
    }
}