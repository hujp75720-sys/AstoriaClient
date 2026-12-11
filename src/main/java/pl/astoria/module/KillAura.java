package pl.astoria.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.concurrent.ThreadLocalRandom;

public class KillAura extends Module {
    private int hitDelay = 0;
    private float lastYaw = 0;
    private float lastPitch = 0;
    private boolean rotated = false;

    public KillAura() {
        super("Aura", "Spokojna silent Aura 1.16.5", "Combat");
        nums.put("Zasieg", 3.05);
        nums.put("Gracze", 1.0);
        nums.put("Moby", 0.0);
        nums.put("Tylko widoczni", 1.0);
        nums.put("Opoznienie", 3.0); // trochę wyżej – mniej spamu
    }

    private static double reach(Vec3d eye, Box b) {
        double x = MathHelper.clamp(eye.x, b.minX, b.maxX);
        double y = MathHelper.clamp(eye.y, b.minY, b.maxY);
        double z = MathHelper.clamp(eye.z, b.minZ, b.maxZ);
        return eye.distanceTo(new Vec3d(x, y, z));
    }

    private float[] getRotations(MinecraftClient mc, LivingEntity target) {
        Vec3d eye = mc.player.getEyePos();
        Box box = target.getBoundingBox();

        // celujemy trochę wyżej w klatkę piersiową (stabilniejsze hitboxy)
        double tx = MathHelper.clamp(eye.x, box.minX + 0.15, box.maxX - 0.15);
        double ty = box.minY + (box.maxY - box.minY) * 0.62;
        double tz = MathHelper.clamp(eye.z, box.minZ + 0.15, box.maxZ - 0.15);

        double dx = tx - eye.x;
        double dy = ty - eye.y;
        double dz = tz - eye.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);

        float yaw = MathHelper.wrapDegrees((float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f);
        float pitch = MathHelper.clamp((float) -(MathHelper.atan2(dy, horiz) * (180.0 / Math.PI)), -90.0f, 90.0f);

        return new float[]{yaw, pitch};
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null) return;

        // przywróć starą rotację dopiero w następnym ticku (najważniejsza zmiana)
        if (rotated) {
            if (mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().sendPacket(
                        new PlayerMoveC2SPacket.LookAndOnGround(lastYaw, lastPitch, mc.player.isOnGround())
                );
            }
            rotated = false;
        }

        if (hitDelay > 0) {
            hitDelay--;
            return;
        }

        // nie atakujemy w trakcie mocnego skoku / spadania
        if (!mc.player.isOnGround() && Math.abs(mc.player.getVelocity().y) > 0.18) {
            return;
        }

        // pełny cooldown (1.16.5 jest wrażliwy)
        if (mc.player.getAttackCooldownProgress(0.5f) < 0.95f) {
            return;
        }

        double range = num("Zasieg");
        Vec3d eye = mc.player.getEyePos();
        Box searchBox = mc.player.getBoundingBox().expand(range + 0.5);

        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;

        for (Entity e : mc.world.getEntitiesByClass(LivingEntity.class, searchBox, Entity::isAlive)) {
            LivingEntity le = (LivingEntity) e;

            if (le == mc.player || le instanceof ArmorStandEntity) continue;

            if (le instanceof PlayerEntity) {
                if (num("Gracze") <= 0) continue;
                if (pl.astoria.Friends.is(le.getName().getString())) continue;
            } else {
                if (num("Moby") <= 0) continue;
            }

            double d = reach(eye, le.getBoundingBox());
            if (d > range) continue;
            if (num("Tylko widoczni") > 0 && !mc.player.canSee(le)) continue;

            // scoring: dystans + trochę HP (bliższe cele mają priorytet)
            double score = d * 14.0 + le.getHealth() * 0.35;
            if (score < bestScore) {
                bestScore = score;
                best = le;
            }
        }

        if (best == null) return;

        // === SILENT HIT ===
        lastYaw = mc.player.getYaw();
        lastPitch = mc.player.getPitch();

        float[] rot = getRotations(mc, best);

        if (mc.getNetworkHandler() != null) {
            mc.getNetworkHandler().sendPacket(
                    new PlayerMoveC2SPacket.LookAndOnGround(rot[0], rot[1], mc.player.isOnGround())
            );
            rotated = true; // przywrócimy w następnym ticku
        }

        // atak
        mc.interactionManager.attackEntity(mc.player, best);
        mc.player.swingHand(Hand.MAIN_HAND);

        // delay – nie stawiaj za nisko
        int baseDelay = Math.max(2, (int) num("Opoznienie"));
        hitDelay = baseDelay + ThreadLocalRandom.current().nextInt(0, 3);
    }
}