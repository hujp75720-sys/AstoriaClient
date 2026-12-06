package pl.astoria.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ElytraItem;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import pl.astoria.Friends;

public class ElytraTarget extends Module {
    private int cd = 0, glideCd = 0;

    public ElytraTarget() {
        super("ElytraTarget", "Elytra leci za najblizszym graczem", "Combat");
        nums.put("Zasieg", 120.0);
        nums.put("Fajerwerki", 1.0);
        nums.put("Opoznienie", 20.0);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (cd > 0) cd--;
        if (glideCd > 0) glideCd--;
        if (mc.currentScreen != null) return;

        PlayerEntity t = null;
        double bd = Double.MAX_VALUE;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player || !p.isAlive() || Friends.is(p.getName().getString())) continue;
            double d = mc.player.distanceTo(p);
            if (d <= num("Zasieg") && d < bd) { bd = d; t = p; }
        }
        if (t == null) {
            mc.inGameHud.setOverlayMessage(Text.literal("ElytraTarget: brak gracza w zasiegu"), false);
            return;
        }

        if (!mc.player.isFallFlying()) {
            boolean hasElytra = mc.player.getEquippedStack(EquipmentSlot.CHEST).getItem() == Items.ELYTRA
                    && ElytraItem.isUsable(mc.player.getEquippedStack(EquipmentSlot.CHEST));
            if (!hasElytra) {
                mc.inGameHud.setOverlayMessage(Text.literal("ElytraTarget: zaloz elytre"), false);
            } else if (!mc.player.isOnGround() && mc.player.getVelocity().y < 0 && glideCd <= 0) {
                mc.player.startFallFlying();
                mc.getNetworkHandler().sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.START_FALL_FLYING));
                glideCd = 10;
            } else {
                mc.inGameHud.setOverlayMessage(Text.literal("ElytraTarget: skocz, elytra otworzy sie sama"), false);
            }
            return;
        }

        mc.inGameHud.setOverlayMessage(Text.literal("ElytraTarget: " + t.getName().getString() + " (" + (int) bd + "m)"), false);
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
