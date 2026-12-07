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

public class AutoHouse extends Module {
    private int cd = 0;
    private int savedSlot = -1;
    private int placedThisTick = 0;

    public AutoHouse() {
        super("AutoDomek", "Zamyka gracza w domku (mniej wykrywalne)", "Utility");
        usesBlocks = true;
        nums.put("Zasieg", 4.4);
        nums.put("Bloki na tick", 2.0);   // lepiej 1-2 niż 3-4
        nums.put("Opoznienie", 1.0);
        blocks.add("minecraft:obsidian");
    }

    @Override
    public void onDisable() {
        restoreSlot();
        cd = 0;
        placedThisTick = 0;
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
        double maxDist = num("Zasieg") + 1.2;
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

        double maxReach = num("Zasieg") + 0.75;
        if (mc.player.getEyePos().distanceTo(Vec3d.ofCenter(pos)) > maxReach) return false;

        Box blockBox = new Box(pos);

        // Twardy check kolizji z Tobą (z zapasem)
        Box myBox = mc.player.getBoundingBox().expand(0.08);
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

    private boolean tryPlace(MinecraftClient mc, BlockPos p) {
        for (Direction d : Direction.values()) {
            BlockPos neighbor = p.offset(d);
            var state = mc.world.getBlockState(neighbor);
            if (state.isReplaceable() || state.isAir()) continue;

            Direction side = d.getOpposite();
            Vec3d hit = Vec3d.ofCenter(neighbor).add(Vec3d.of(side.getVector()).multiply(0.5));

            if (mc.player.getEyePos().distanceTo(hit) > num("Zasieg") + 0.75) continue;

            // === SILENT ===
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

            // Od razu przywracamy starą rotację
            if (mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().sendPacket(
                        new PlayerMoveC2SPacket.LookAndOnGround(oldYaw, oldPitch, mc.player.isOnGround())
                );
            }
            return true;
        }
        return false;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null) return;

        placedThisTick = 0;

        if (cd > 0) {
            cd--;
            return;
        }

        // Jak mocno skaczesz – nie stawiaj (mniej rubberbandu)
        if (!mc.player.isOnGround() && mc.player.getVelocity().y > 0.28) {
            return;
        }

        // Jak bijesz – nie przeszkadzaj
        if (mc.options.attackKey.isPressed()) {
            return;
        }

        PlayerEntity t = target(mc);
        if (t == null) {
            restoreSlot();
            return;
        }

        BlockPos base = t.getBlockPos();
        List<Entity> nearby = mc.world.getOtherEntities(mc.player, new Box(base).expand(2.8));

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

        // Najpierw dół, potem bliżej Ciebie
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

        int maxPerTick = Math.max(1, (int) num("Bloki na tick"));

        for (BlockPos p : todo) {
            if (placedThisTick >= maxPerTick) break;
            if (tryPlace(mc, p)) {
                placedThisTick++;
            }
        }

        if (placedThisTick > 0) {
            cd = Math.max(1, (int) num("Opoznienie"));
        }
    }
}