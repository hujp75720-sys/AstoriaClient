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
import java.util.concurrent.ThreadLocalRandom;

public class AutoDrip extends Module {
    private int cd = 0;
    private int step = 0; // 0 = szukaj/stawiaj, 1 = czekaj na place, 2 = shift-klik
    private BlockPos activeTrap = null;
    private int savedSlot = -1;
    private boolean wasSneaking = false;

    // Rotacja
    private boolean needRestore = false;
    private float restoreYaw, restorePitch;
    private int holdRotation = 0;

    public AutoDrip() {
        super("AutoDrip", "Stawia dripstone + shift-klika klapę (silent + stabilny)", "Combat");
        usesBlocks = true;
        nums.put("Zasieg", 4.3);
        nums.put("Opoznienie", 3.0);
        blocks.add("minecraft:pointed_dripstone");
    }

    @Override
    public void onDisable() {
        forceStopSneak(MinecraftClient.getInstance());
        restoreSlot();
        activeTrap = null;
        step = 0;
        needRestore = false;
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

        // Już stoi → sukces
        if (mc.world.getBlockState(placePos).isOf(Blocks.POINTED_DRIPSTONE)) {
            return true;
        }

        if (!mc.world.getBlockState(placePos).isReplaceable()) {
            return false;
        }

        for (Direction d : Direction.values()) {
            BlockPos neighbor = placePos.offset(d);
            BlockState ns = mc.world.getBlockState(neighbor);
            if (ns.isReplaceable() || ns.isAir()) continue;

            Direction side = d.getOpposite();
            Vec3d hit = Vec3d.ofCenter(neighbor).add(Vec3d.of(side.getVector()).multiply(0.5));

            if (mc.player.getEyePos().distanceTo(hit) > num("Zasieg") + 0.65) continue;

            int slot = slotFor(mc);
            if (slot < 0) return false;

            if (mc.player.getInventory().selectedSlot != slot) {
                if (savedSlot == -1) savedSlot = mc.player.getInventory().selectedSlot;
                mc.player.getInventory().selectedSlot = slot;
                if (mc.getNetworkHandler() != null) {
                    mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
                }
            }

            // Zapamiętaj starą rotację – przywrócimy później
            restoreYaw = mc.player.getYaw();
            restorePitch = mc.player.getPitch();

            float[] rot = getRotations(mc, hit);

            if (mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().sendPacket(
                        new PlayerMoveC2SPacket.LookAndOnGround(rot[0], rot[1], mc.player.isOnGround())
                );
            }

            boolean accepted = mc.interactionManager.interactBlock(
                    mc.player,
                    Hand.MAIN_HAND,
                    new BlockHitResult(hit, side, neighbor, false)
            ).isAccepted();

            if (accepted) {
                mc.player.swingHand(Hand.MAIN_HAND);
                needRestore = true;
                holdRotation = 4 + ThreadLocalRandom.current().nextInt(2);
                return true;
            }
        }
        return false;
    }

    private void shiftClickTrapdoor(MinecraftClient mc, BlockPos pos) {
        Vec3d hit = Vec3d.ofCenter(pos).add(0, 0.15, 0);

        restoreYaw = mc.player.getYaw();
        restorePitch = mc.player.getPitch();

        float[] rot = getRotations(mc, hit);

        // 1. Rotacja
        if (mc.getNetworkHandler() != null) {
            mc.getNetworkHandler().sendPacket(
                    new PlayerMoveC2SPacket.LookAndOnGround(rot[0], rot[1], mc.player.isOnGround())
            );
        }

        // 2. Sneak
        startSneak(mc);

        // 3. Klik
        mc.interactionManager.interactBlock(
                mc.player,
                Hand.MAIN_HAND,
                new BlockHitResult(hit, Direction.UP, pos, false)
        );
        mc.player.swingHand(Hand.MAIN_HAND);

        needRestore = true;
        holdRotation = 3;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null) return;

        // Przywracanie rotacji po kilku tickach
        if (needRestore) {
            if (holdRotation > 0) {
                holdRotation--;
            } else {
                if (mc.getNetworkHandler() != null) {
                    mc.getNetworkHandler().sendPacket(
                            new PlayerMoveC2SPacket.LookAndOnGround(restoreYaw, restorePitch, mc.player.isOnGround())
                    );
                }
                needRestore = false;
            }
        }

        if (cd > 0) {
            cd--;
            return;
        }

        int delay = Math.max(2, (int) num("Opoznienie"));

        // === Szukanie klapy ===
        if (activeTrap == null || !(mc.world.getBlockState(activeTrap).getBlock() instanceof TrapdoorBlock)) {
            activeTrap = findNearestTrapdoor(mc);
            step = 0;
            forceStopSneak(mc);
        }

        if (activeTrap == null) {
            forceStopSneak(mc);
            restoreSlot();
            return;
        }

        // Za daleko
        if (mc.player.getEyePos().distanceTo(Vec3d.ofCenter(activeTrap)) > num("Zasieg") + 0.3) {
            activeTrap = null;
            step = 0;
            forceStopSneak(mc);
            return;
        }

        BlockPos under = activeTrap.down();
        boolean hasDrip = mc.world.getBlockState(under).isOf(Blocks.POINTED_DRIPSTONE);

        // === STEP 0: Stawianie dripstone ===
        if (step == 0) {
            if (hasDrip) {
                step = 2; // już jest → od razu do klika
                cd = 1;
                return;
            }

            if (tryPlaceDripstone(mc, activeTrap)) {
                step = 1; // czekamy aż się postawi
                cd = delay;
            } else {
                // Nie udało się – szukaj innej
                activeTrap = null;
                cd = delay;
            }
            return;
        }

        // === STEP 1: Czekamy na pojawienie się dripstone ===
        if (step == 1) {
            if (hasDrip) {
                step = 2;
                cd = 1;
            } else {
                // Jeszcze nie ma – spróbuj jeszcze raz postawić albo poczekaj
                if (tryPlaceDripstone(mc, activeTrap)) {
                    cd = delay;
                } else {
                    cd = 2;
                }
            }
            return;
        }

        // === STEP 2: Shift + klik klapy ===
        if (step == 2) {
            if (!hasDrip) {
                // Dripstone zniknął / nie ma – wróć do stawiania
                step = 0;
                cd = 1;
                return;
            }

            shiftClickTrapdoor(mc, activeTrap);

            // Po kliknięciu resetujemy i bierzemy następną klapę
            step = 0;
            activeTrap = null;
            forceStopSneak(mc);
            restoreSlot();
            cd = delay + 2 + ThreadLocalRandom.current().nextInt(2);
        }
    }
}