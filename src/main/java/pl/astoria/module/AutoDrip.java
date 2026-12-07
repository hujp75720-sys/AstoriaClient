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
    private int step = 0; // 0 = stawianie dripstone, 1 = shift-klik klapy
    private BlockPos activeTrap = null;
    private int savedSlot = -1;

    public AutoDrip() {
        super("AutoDrip", "Stawia dripstone pod klapą i spuszcza go", "Combat");
        usesBlocks = true;
        nums.put("Zasieg", 4.5);
        nums.put("Opoznienie", 1.0);
        blocks.add("minecraft:pointed_dripstone");
    }

    @Override
    public void onDisable() {
        stopSneak(MinecraftClient.getInstance());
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

    private void startSneak(MinecraftClient mc) {
        if (mc.player == null) return;
        mc.player.setSneaking(true);
        if (mc.getNetworkHandler() != null) {
            mc.getNetworkHandler().sendPacket(
                    new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.PRESS_SHIFT_KEY)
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
                    new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.RELEASE_SHIFT_KEY)
            );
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
            for (int dy = -2; dy <= 2; dy++) {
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

    private boolean tryPlaceDripstone(MinecraftClient mc, BlockPos underTrap) {
        // Miejsce pod klapą
        BlockPos placePos = underTrap.down();

        if (!mc.world.getBlockState(placePos).isReplaceable()) {
            return false; // już coś stoi
        }

        // Szukamy sąsiada do postawienia
        for (Direction d : Direction.values()) {
            BlockPos neighbor = placePos.offset(d);
            BlockState neighborState = mc.world.getBlockState(neighbor);
            if (neighborState.isReplaceable() || neighborState.isAir()) continue;

            Direction side = d.getOpposite();
            Vec3d hit = Vec3d.ofCenter(neighbor).add(Vec3d.of(side.getVector()).multiply(0.5));

            if (mc.player.getEyePos().distanceTo(hit) > num("Zasieg") + 0.8) continue;

            // Przełącz na dripstone
            int slot = slotFor(mc);
            if (slot < 0) return false;

            if (mc.player.getInventory().selectedSlot != slot) {
                if (savedSlot == -1) savedSlot = mc.player.getInventory().selectedSlot;
                mc.player.getInventory().selectedSlot = slot;
                if (mc.getNetworkHandler() != null) {
                    mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
                }
            }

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
            return true;
        }
        return false;
    }

    private void clickTrapdoor(MinecraftClient mc, BlockPos pos, boolean sneak) {
        Vec3d hit = Vec3d.ofCenter(pos).add(0.0, 0.25, 0.0);
        float[] rot = getRotations(mc, hit);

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

        // Od razu puść shift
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

        // Znajdź / odśwież target
        if (activeTrap == null || !(mc.world.getBlockState(activeTrap).getBlock() instanceof TrapdoorBlock)) {
            activeTrap = findNearestTrapdoor(mc);
            step = 0;
        }

        if (activeTrap == null) {
            stopSneak(mc);
            restoreSlot();
            return;
        }

        // Za daleko?
        if (mc.player.getEyePos().distanceTo(Vec3d.ofCenter(activeTrap)) > num("Zasieg")) {
            activeTrap = findNearestTrapdoor(mc);
            step = 0;
            if (activeTrap == null) {
                stopSneak(mc);
                restoreSlot();
                return;
            }
        }

        BlockPos under = activeTrap.down();
        boolean hasDripstone = mc.world.getBlockState(under).isOf(Blocks.POINTED_DRIPSTONE);

        if (step == 0) {
            // Najpierw postaw dripstone jeśli go nie ma
            if (!hasDripstone) {
                if (tryPlaceDripstone(mc, activeTrap)) {
                    cd = delay;
                    return;
                } else {
                    // Nie dało się postawić – spróbuj następną klapę
                    activeTrap = null;
                    step = 0;
                    cd = delay;
                    return;
                }
            }

            // Dripstone już jest → przejdź do spuszczania
            step = 1;
        }

        if (step == 1) {
            // Shift-klik klapy żeby spuścić
            clickTrapdoor(mc, activeTrap, true);
            step = 0;
            activeTrap = null; // weź następną w kolejnym ticku
            cd = delay;
            restoreSlot();
        }
    }
}