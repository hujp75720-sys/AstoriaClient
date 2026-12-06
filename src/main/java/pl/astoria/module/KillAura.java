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

    public KillAura() {
        super("Aura", "Automatycznie bije graczy i/lub moby", "Combat");
        nums.put("Zasieg", 3.0);
        nums.put("Gracze", 1.0);
        nums.put("Moby", 0.0);
        nums.put("Tylko widoczni", 1.0);
        nums.put("Predkosc obrotu", 45.0);
    }

    private static double reach(Vec3d eye, Box b) {
        double x = MathHelper.clamp(eye.x, b.minX, b.maxX);
        double y = MathHelper.clamp(eye.y, b.minY, b.maxY);
        double z = MathHelper.clamp(eye.z, b.minZ, b.maxZ);
        return eye.distanceTo(new Vec3d(x, y, z));
    }

    private float[] getTargetRotations(MinecraftClient mc, LivingEntity target) {
        Vec3d eye = mc.player.getEyePos();
        Box box = target.getBoundingBox();

        double jitterX = ThreadLocalRandom.current().nextDouble(-0.08, 0.08);
        double jitterY = ThreadLocalRandom.current().nextDouble(-0.10, 0.10);
        double jitterZ = ThreadLocalRandom.current().nextDouble(-0.08, 0.08);

        double tx = MathHelper.clamp(eye.x, box.minX + 0.05, box.maxX - 0.05) + jitterX;
        double ty = box.minY + (box.maxY - box.minY) * 0.65 + jitterY;
        double tz = MathHelper.clamp(eye.z, box.minZ + 0.05, box.maxZ - 0.05) + jitterZ;

        double dx = tx - eye.x;
        double dy = ty - eye.y;
        double dz = tz - eye.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);

        float yaw = MathHelper.wrapDegrees((float) (MathHelper.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f);
        float pitch = MathHelper.clamp((float) -(MathHelper.atan2(dy, horiz) * (180.0 / Math.PI)), -90.0f, 90.0f);
        return new float[]{yaw, pitch};
    }

    private float stepAngle(float current, float target, float maxStep) {
        float diff = MathHelper.wrapDegrees(target - current);
        if (Math.abs(diff) <= maxStep) {
            return target;
        }
        return current + Math.copySign(maxStep, diff);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null) return;

        if (hitDelay > 0) {
            hitDelay--;
            return;
        }

        double range = num("Zasieg");
        Vec3d eye = mc.player.getEyePos();
        Box searchBox = mc.player.getBoundingBox().expand(range + 1.5);

        LivingEntity best = null;
        double bd = Double.MAX_VALUE;

        for (LivingEntity le : mc.world.getEntitiesByClass(LivingEntity.class, searchBox, Entity::isAlive)) {
            if (le == mc.player || le instanceof ArmorStandEntity) continue;
            if (le instanceof PlayerEntity fp) {
                if (num("Gracze") <= 0) continue;
                if (pl.astoria.Friends.is(fp.getName().getString())) continue;
            } else if (num("Moby") <= 0) {
                continue;
            }

            double d = reach(eye, le.getBoundingBox());
            if (d > range) continue;
            if (num("Tylko widoczni") > 0 && !mc.player.canSee(le)) continue;

            double score = le.getHealth() * 10.0 + d;
            if (score < bd) {
                bd = score;
                best = le;
            }
        }

        if (best == null) return;

        float[] desired = getTargetRotations(mc, best);
        float turnSpeed = (float) MathHelper.clamp(num("Predkosc obrotu"), 5.0, 180.0);

        float newYaw = MathHelper.wrapDegrees(stepAngle(mc.player.getYaw(), desired[0], turnSpeed));
        float newPitch = MathHelper.clamp(stepAngle(mc.player.getPitch(), desired[1], turnSpeed), -90.0f, 90.0f);

        mc.player.setYaw(newYaw);
        mc.player.setPitch(newPitch);

        if (mc.player.getAttackCooldownProgress(0.5f) >= 0.94f) {
            if (mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().sendPacket(
                        new PlayerMoveC2SPacket.LookAndOnGround(newYaw, newPitch, mc.player.isOnGround())
                );
            }
            mc.interactionManager.attackEntity(mc.player, best);
            mc.player.swingHand(Hand.MAIN_HAND);
            hitDelay = ThreadLocalRandom.current().nextInt(0, 2);
        }
    }
}