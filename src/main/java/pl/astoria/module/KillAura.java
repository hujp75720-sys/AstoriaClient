package pl.astoria.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

public class KillAura extends Module {
    public KillAura() {
        super("Aura", "Automatycznie bije najblizszych graczy");
        nums.put("Zasieg", 3.8);
        nums.put("Obrot", 1.0);
        nums.put("Tylko gracze", 1.0);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.currentScreen != null) return;
        Entity best = null;
        double bd = Double.MAX_VALUE;
        for (Entity e : mc.world.getEntities()) {
            if (e == mc.player || !(e instanceof LivingEntity le) || !le.isAlive()) continue;
            if (num("Tylko gracze") > 0 && !(e instanceof PlayerEntity)) continue;
            double d = mc.player.distanceTo(e);
            if (d <= num("Zasieg") && d < bd) { bd = d; best = e; }
        }
        if (best == null) return;
        if (num("Obrot") > 0) {
            Vec3d t = best.getEyePos().subtract(mc.player.getEyePos());
            double h = Math.sqrt(t.x * t.x + t.z * t.z);
            mc.player.setYaw((float) Math.toDegrees(Math.atan2(t.z, t.x)) - 90f);
            mc.player.setPitch((float) -Math.toDegrees(Math.atan2(t.y, h)));
        }
        if (mc.player.getAttackCooldownProgress(0.5f) >= 0.95f) {
            mc.interactionManager.attackEntity(mc.player, best);
            mc.player.swingHand(Hand.MAIN_HAND);
        }
    }
}
