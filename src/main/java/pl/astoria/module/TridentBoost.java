package pl.astoria.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.util.Hand;

public class TridentBoost extends Module {
    private int cd = 0;

    public TridentBoost() {
        super("TridentBoost", "Latanie trójzębem w powietrzu (bez wody)", "Combat");
        nums.put("Sila", 1.6);
        nums.put("Opoznienie", 8.0);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.getNetworkHandler() == null) return;
        if (mc.currentScreen != null) return;
        if (cd > 0) {
            cd--;
            return;
        }

        ItemStack main = mc.player.getMainHandStack();
        ItemStack off = mc.player.getOffHandStack();

        boolean hasTrident = main.isOf(Items.TRIDENT) || off.isOf(Items.TRIDENT);
        if (!hasTrident) return;

        // Działa tylko gdy jesteś w powietrzu
        if (mc.player.isOnGround() || mc.player.isTouchingWater() || mc.player.isInLava()) return;

        Hand hand = main.isOf(Items.TRIDENT) ? Hand.MAIN_HAND : Hand.OFF_HAND;

        // Używamy trójzęba (riptide-like)
        mc.interactionManager.interactItem(mc.player, hand);
        mc.player.swingHand(hand);

        // Lekki boost do przodu + w górę
        double power = num("Sila") * 0.42;
        float yaw = mc.player.getYaw() * 0.017453292F;
        float pitch = mc.player.getPitch() * 0.017453292F;

        double mx = -Math.sin(yaw) * Math.cos(pitch) * power;
        double my = -Math.sin(pitch) * power * 0.75 + 0.18;
        double mz = Math.cos(yaw) * Math.cos(pitch) * power;

        mc.player.addVelocity(mx, my, mz);
        mc.player.velocityModified = true;

        cd = Math.max(4, (int) num("Opoznienie"));
    }
}