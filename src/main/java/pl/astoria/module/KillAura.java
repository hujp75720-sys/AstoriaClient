package pl.astoria.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;

public class KillAura extends Module {
    public KillAura() {
        super("Aura", "Automatycznie bije najblizszych graczy", "Combat");
        nums.put("Zasieg", 3.8);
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
            if (e instanceof PlayerEntity fp && pl.astoria.Friends.is(fp.getName().getString())) continue;
            double d = mc.player.distanceTo(e);
            if (d <= num("Zasieg") && d < bd) { bd = d; best = e; }
        }
        if (best == null) return;
        if (mc.player.getAttackCooldownProgress(0.5f) >= 0.95f) {
            mc.interactionManager.attackEntity(mc.player, best);
            mc.player.swingHand(Hand.MAIN_HAND);
        }
    }
}
