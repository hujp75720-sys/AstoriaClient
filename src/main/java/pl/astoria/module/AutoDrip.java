package pl.astoria.module;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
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
    private int step = 0; // 0 = stawianie, 1 = shift-klik
    private BlockPos activeTrap = null;
    private int savedSlot = -1;
    private boolean wasSneaking = false;

    public AutoDrip() {
        super("AutoDrip", "Stawia dripstone + shift-klika klapę (silent)", "Combat");
        usesBlocks = true;
        nums.put("Zasieg", 4.4);
        nums.put("Opoznienie", 2.0);
        blocks.add("minecraft:pointed_dripstone");
    }

    @Override
    public void onDisable() {
        forceStopSneak(MinecraftClient.getInstance());
        restoreSlot();
        activeTrap = null;
        step = 0;
        super.onDisable();
    }

    private void restoreSlot() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (savedSlot != -1 && mc != null && mc.player != null) {
            if (mc.player.getInventory().selectedSlot != savedSlot) {
                mc.player.getInventory().selectedSlot = savedSlot;
                if (mc.getNetworkHandler() != null) {
                    mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(savedSlot));
                }
            }
            savedSlot = -1;
        }
    }

    private void forceStopSneak(MinecraftClient mc) {
        if (mc.player == null) return;
        if (mc.player.isSneaking() || wasSneaking) {
            mc.player.setSneaking(false);
            if (mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().sendPacket(
                        new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.RELEASE_SHIFT_KEY)
                );
            }
            wasSneaking = false;
        }
    }

    private void startSneak(MinecraftClient mc) {
        if (mc.player == null) return;
        if (!mc.player.isSneaking()) {
            mc.player.setSneaking(true);
            if (mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().sendPacket(
                        new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.PRESS_SHIFT_KEY)
                );
            }
            wasSneaking = true;
        }
    }

    private int slotFor(MinecraftClient mc) {
        if (mc.player == null) return -1;
        var inv = mc.player.getInventory();
        for (String id : blocks) {
            Identifier parsed = Identifier.tryParse(id);
            if (parsed == null) continue;
            Item item = Registries.ITEM.get(parsed);
            if (item == Items.AIR) continue;
            for (int i = 0; i < 9; i++) {
                if (!inv.getStack(i).isEmpty() && inv.getStack(i).getItem() == item) {
                    return i;
                }
            }
        }
        return -1;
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
            for (int dy = -2; dy <= 3; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos pos = origin.add(dx, dy, dz);
                    BlockState state = mc.world.getBlockState(pos);
                    if (state.getBlock() instanceof TrapdoorBlock) {
                        if (mc.player.getEyePos().distanceTo(Vec3d.ofCenter(pos)) <= maxDist) {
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

    private boolean tryPlaceDripstone(MinecraftClient mc, BlockPos trapPos) {
        BlockPos placePos = trapPos.down();

        if (!mc.world.getBlockState(placePos).isReplaceable()) {
            return mc.world.getBlockState(placePos).isOf(Blocks.POINTED_DRIPSTONE);
        }

        for (Direction d : Direction.values()) {
            BlockPos neighbor = placePos.offset(d);
            BlockState ns = mc.world.getBlockState(neighbor);
            if (ns.isReplaceable() || ns.isAir()) continue;

            Direction side = d.getOpposite();
            Vec3d hit = Vec3d.ofCenter(neighbor).add(Vec3d.of(side.getVector()).multiply(0.5));

            if (mc.player.getEyePos().distanceTo(hit) > num("Zasieg") + 0.7) continue;

            int slot = slotFor(mc);
            if (slot < 0) return false;

            if (mc.player.getInventory().selectedSlot != slot) {
                if (savedSlot == -1) savedSlot = mc.player.getInventory().selectedSlot;
                mc.player.getInventory().selectedSlot = slot;
                if (mc.getNetworkHandler() != null) {
                    mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
                }
            }

            // Silent rotation
            float oldYaw = mc.player.getYaw();
            float oldPitch = mc.player.getPitch();
            float[] rot = getRotations(mc, hit);

            if (mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().sendPacket(
                        new PlayerMoveC2SPacket.LookAndOnGround(rot[0], rot[1], mc.player.isOnGround())
                );
            }

            mc.interactionManager.interactBlock(
                    mc.player,
                    Hand.MAIN_HAND,
                    new BlockHitResult(hit, side, neighbor, false)
            );
            mc.player.swingHand(Hand.MAIN_HAND);

            // Przywróć starą rotację
            if (mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().sendPacket(
                        new PlayerMoveC2SPacket.LookAndOnGround(oldYaw, oldPitch, mc.player.isOnGround())
                );
            }
            return true;
        }
        return false;
    }

    private void shiftClickTrapdoor(MinecraftClient mc, BlockPos pos) {
        Vec3d hit = Vec3d.ofCenter(pos).add(0, 0.2, 0);

        float oldYaw = mc.player.getYaw();
        float oldPitch = mc.player.getPitch();
        float[] rot = getRotations(mc, hit);

        // 1. Wyślij rotację
        if (mc.getNetworkHandler() != null) {
            mc.getNetworkHandler().sendPacket(
                    new PlayerMoveC2SPacket.LookAndOnGround(rot[0], rot[1], mc.player.isOnGround())
            );
        }

        // 2. Wciśnij shift
        startSneak(mc);

        // 3. Kliknij klapę
        mc.interactionManager.interactBlock(
                mc.player,
                Hand.MAIN_HAND,
                new BlockHitResult(hit, Direction.UP, pos, false)
        );
        mc.player.swingHand(Hand.MAIN_HAND);

        // 4. Puść shift
        forceStopSneak(mc);

        // 5. Przywróć rotację
        if (mc.getNetworkHandler() != null) {
            mc.getNetworkHandler().sendPacket(
                    new PlayerMoveC2SPacket.LookAndOnGround(oldYaw, oldPitch, mc.player.isOnGround())
            );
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
            forceStopSneak(mc);
            restoreSlot();
            return;
        }

        if (mc.player.getEyePos().distanceTo(Vec3d.ofCenter(activeTrap)) > num("Zasieg")) {
            activeTrap = null;
            step = 0;
            forceStopSneak(mc);
            return;
        }

        BlockPos under = activeTrap.down();
        boolean hasDrip = mc.world.getBlockState(under).isOf(Blocks.POINTED_DRIPSTONE);

        if (step == 0) {
            if (!hasDrip) {
                if (tryPlaceDripstone(mc, activeTrap)) {
                    cd = delay;
                    return;
                } else {
                    // Nie dało się postawić - szukaj innej klapy
                    activeTrap = null;
                    cd = delay;
                    return;
                }
            }
            step = 1;
        }

        if (step == 1) {
            shiftClickTrapdoor(mc, activeTrap);
            step = 0;
            activeTrap = null; // weź następną
            cd = delay + 1;
            restoreSlot();
        }
    }
}