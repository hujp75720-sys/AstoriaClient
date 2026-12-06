package pl.astoria.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class KillAura extends Module {
    public KillAura() {
        super("Aura", "Automatycznie bije najblizszych graczy", "Combat");
        nums.put("Zasieg", 3.0);
        nums.put("Tylko gracze", 1.0);
        nums.put("Tylko widoczni", 1.0);
    }

    /** Odleglosc od oczu do najblizszego punktu hitboxa celu. */
    private static double reach(Vec3d eye, Box b) {
        double x = MathHelper.clamp(eye.x, b.minX, b.maxX);
        double y = MathHelper.clamp(eye.y, b.minY, b.maxY);
        double z = MathHelper.clamp(eye.z, b.minZ, b.maxZ);
        return eye.distanceTo(new Vec3d(x, y, z));
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.currentScreen != null) return;
        Vec3d eye = mc.player.getEyePos();
        LivingEntity best = null;
        double bd = Double.MAX_VALUE;
        for (Entity e : mc.world.getEntities()) {
            if (e == mc.player || !(e instanceof LivingEntity le) || !le.isAlive()) continue;
            if (num("Tylko gracze") > 0 && !(e instanceof PlayerEntity)) continue;
            if (e instanceof PlayerEntity fp && pl.astoria.Friends.is(fp.getName().getString())) continue;
            double d = reach(eye, e.getBoundingBox());
            if (d > num("Zasieg")) continue;
            if (num("Tylko widoczni") > 0 && !mc.player.canSee(e)) continue;
            // najpierw ten z najmniejszym zdrowiem, potem najblizszy
            double score = le.getHealth() * 10 + d;
            if (score < bd) { bd = score; best = le; }
        }
        if (best == null) return;
        if (mc.player.getAttackCooldownProgress(0.5f) >= 1.0f) {
            mc.interactionManager.attackEntity(mc.player, best);
            mc.player.swingHand(Hand.MAIN_HAND);
        }
    }
}
