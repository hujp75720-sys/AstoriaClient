package pl.astoria.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import pl.astoria.Friends;

public class ElytraTarget extends Module {
    private int cd = 0;

    public ElytraTarget() {
        super("ElytraTarget", "Elytra leci za najblizszym graczem", "Combat");
        nums.put("Zasieg", 120.0);
        nums.put("Fajerwerki", 1.0);
        nums.put("Opoznienie", 20.0);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (cd > 0) cd--;
        if (mc.currentScreen != null || !mc.player.isFallFlying()) return;
        PlayerEntity t = null;
        double bd = Double.MAX_VALUE;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player || !p.isAlive() || Friends.is(p.getName().getString())) continue;
            double d = mc.player.distanceTo(p);
            if (d <= num("Zasieg") && d < bd) { bd = d; t = p; }
        }
        if (t == null) return;

        Vec3d to = t.getPos().add(0, t.getHeight() * 0.5, 0).subtract(mc.player.getEyePos());
        double hz = Math.hypot(to.x, to.z);
        mc.player.setYaw((float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90f);
        mc.player.setPitch((float) -Math.toDegrees(Math.atan2(to.y, hz)));

        if (num("Fajerwerki") > 0 && cd <= 0 && bd > 6 && mc.player.getVelocity().length() < 1.4) {
            var inv = mc.player.getInventory();
            for (int i = 0; i < 9; i++) {
                if (inv.getStack(i).getItem() == Items.FIREWORK_ROCKET) {
                    int prev = inv.selectedSlot;
                    inv.selectedSlot = i;
                    mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
                    inv.selectedSlot = prev;
                    cd = (int) Math.max(5, num("Opoznienie"));
                    break;
                }
            }
        }
    }
}
