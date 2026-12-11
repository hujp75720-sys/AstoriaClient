package pl.astoria.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class AutoHouse extends Module {
    private int cd = 0;
    private int savedSlot = -1;
    private int placeCooldown = 0;

    // Rotacja – trzymamy ją dłużej
    private float currentYaw = 0;
    private float currentPitch = 0;
    private boolean hasTargetRotation = false;
    private int rotationHoldTicks = 0;

    public AutoHouse() {
        super("AutoDomek", "Zamyka gracza w domku (Grim-friendly)", "Utility");
        usesBlocks = true;
        nums.put("Zasieg", 4.2);
        nums.put("Opoznienie", 5.0);        // bazowy delay między place'ami
        nums.put("Trzymanie rotacji", 6.0); // ile ticków trzyma rotację po place
        blocks.add("minecraft:obsidian");
    }

    @Override
    public void onDisable() {
        restoreSlot();
        hasTargetRotation = false;
        cd = 0;
        placeCooldown = 0;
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

    private PlayerEntity target(MinecraftClient mc) {
        if (mc.world == null || mc.player == null) return null;
        double maxDist = num("Zasieg") + 0.9;
        Box searchBox = mc.player.getBoundingBox().expand(maxDist);

        PlayerEntity best = null;
        double bd = Double.MAX_VALUE;

        for (PlayerEntity p : mc.world.getEntitiesByClass(PlayerEntity.class, searchBox, e -> true)) {
            if (p == mc.player || !p.isAlive() || p.isSpectator()) continue;
            if (pl.astoria.Friends.is(p.getName().getString())) continue;
            double d = mc.player.distanceTo(p);
            if (d <= maxDist && d < bd) {
                bd = d;
                best = p;
            }
        }
        return best;
    }

    private boolean canPlaceAt(MinecraftClient mc, BlockPos pos, List<Entity> nearby) {
        if (mc.world == null || mc.player == null) return false;
        if (!mc.world.getBlockState(pos).isReplaceable()) return false;

        double maxReach = num("Zasieg") + 0.55;
        if (mc.player.getEyePos().distanceTo(Vec3d.ofCenter(pos)) > maxReach) return false;

        Box blockBox = new Box(pos);
        Box myBox = mc.player.getBoundingBox().expand(0.15);
        if (myBox.intersects(blockBox)) return false;

        for (Entity e : nearby) {
            if (e == mc.player || !e.isAlive() || e.isSpectator()) continue;
            if (e.getBoundingBox().intersects(blockBox)) return false;
        }
        return true;
    }

    private float[] getRotations(MinecraftClient mc, Vec3d target) {
        Vec3d eye = mc.player.getEyePos();
        double dx = target.x - eye.x;
        double dy = target.y - eye.y;
        double dz = target.z - eye.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);

        float yaw = MathHelper.wrapDegrees((float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f);
        float pitch = MathHelper.clamp((float) -(MathHelper.atan2(dy, horiz) * (180.0 / Math.PI)), -90.0f, 90.0f);
        return new float[]{yaw, pitch};
    }

    /** Sprawdza czy różnica rotacji nie jest zbyt duża (Grim RotationPlace) */
    private boolean isRotationSafe(float currentYaw, float currentPitch, float targetYaw, float targetPitch) {
        float yawDiff = MathHelper.wrapDegrees(targetYaw - currentYaw);
        float pitchDiff = targetPitch - currentPitch;

        // Grim lubi jak różnica nie jest ekstremalna w 1 tick
        return Math.abs(yawDiff) < 95.0f && Math.abs(pitchDiff) < 70.0f;
    }

    private boolean tryPlace(MinecraftClient mc, BlockPos p) {
        for (Direction d : Direction.values()) {
            BlockPos neighbor = p.offset(d);
            var state = mc.world.getBlockState(neighbor);
            if (state.isReplaceable() || state.isAir()) continue;

            Direction side = d.getOpposite();
            Vec3d hit = Vec3d.ofCenter(neighbor).add(Vec3d.of(side.getVector()).multiply(0.5));

            if (mc.player.getEyePos().distanceTo(hit) > num("Zasieg") + 0.6) continue;

            float[] rot = getRotations(mc, hit);

            // Bezpieczeństwo rotacji
            if (!isRotationSafe(mc.player.getYaw(), mc.player.getPitch(), rot[0], rot[1])) {
                continue;
            }

            // Ustawiamy rotację i trzymamy ją
            currentYaw = rot[0];
            currentPitch = rot[1];
            hasTargetRotation = true;
            rotationHoldTicks = (int) num("Trzymanie rotacji") + ThreadLocalRandom.current().nextInt(0, 3);

            if (mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().sendPacket(
                        new PlayerMoveC2SPacket.LookAndOnGround(currentYaw, currentPitch, mc.player.isOnGround())
                );
            }

            boolean success = mc.interactionManager.interactBlock(
                    mc.player,
                    Hand.MAIN_HAND,
                    new BlockHitResult(hit, side, neighbor, false)
            ).isAccepted();

            if (success) {
                mc.player.swingHand(Hand.MAIN_HAND);
                return true;
            }
        }
        return false;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null) return;

        // Trzymamy rotację przez kilka ticków (wygląda naturalniej)
        if (hasTargetRotation) {
            if (rotationHoldTicks > 0) {
                rotationHoldTicks--;
                // opcjonalnie można lekko korygować, ale na razie trzymamy
            } else {
                hasTargetRotation = false;
            }
        }

        if (placeCooldown > 0) {
            placeCooldown--;
            return;
        }

        if (cd > 0) {
            cd--;
            return;
        }

        // Nie stawiaj podczas skoku / szybkiego ruchu
        if (!mc.player.isOnGround() && Math.abs(mc.player.getVelocity().y) > 0.18) return;

        Vec3d vel = mc.player.getVelocity();
        double horizontalSpeed = Math.sqrt(vel.x * vel.x + vel.z * vel.z);
        if (horizontalSpeed > 0.28) return;

        if (mc.options.attackKey.isPressed()) return;

        PlayerEntity t = target(mc);
        if (t == null) {
            restoreSlot();
            hasTargetRotation = false;
            return;
        }

        BlockPos base = t.getBlockPos();
        List<Entity> nearby = mc.world.getOtherEntities(mc.player, new Box(base).expand(2.5));

        List<BlockPos> todo = new ArrayList<>();

        for (int dy = 0; dy <= 2; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    boolean isWall = Math.abs(dx) == 1 || Math.abs(dz) == 1;
                    if (dy < 2 && !isWall) continue;
                    BlockPos p = base.add(dx, dy, dz);
                    if (canPlaceAt(mc, p, nearby)) {
                        todo.add(p);
                    }
                }
            }
        }

        if (todo.isEmpty()) {
            restoreSlot();
            return;
        }

        // Najpierw dół + bliżej gracza
        todo.sort(Comparator
                .comparingInt(BlockPos::getY)
                .thenComparingDouble(p -> mc.player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(p)))
        );

        int slot = slotFor(mc);
        if (slot < 0) {
            restoreSlot();
            return;
        }

        if (mc.player.getInventory().selectedSlot != slot) {
            if (savedSlot == -1) savedSlot = mc.player.getInventory().selectedSlot;
            mc.player.getInventory().selectedSlot = slot;
            if (mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
            }
        }

        // === TYLKO 1 BLOK ===
        BlockPos targetPos = todo.get(0);
        if (tryPlace(mc, targetPos)) {
            // Duży delay + random (Grim FastPlace)
            int baseDelay = Math.max(4, (int) num("Opoznienie"));
            placeCooldown = baseDelay + ThreadLocalRandom.current().nextInt(0, 4);
            cd = 1;
        }
    }
}