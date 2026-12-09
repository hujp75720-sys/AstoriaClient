package pl.astoria.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

public class TridentBoost extends Module {
    private int cd = 0;

    public TridentBoost() {
        super("TridentBoost", "Latanie trójzębem w powietrzu (bez wody)", "Combat");
        nums.put("Sila", 1.5);
        nums.put("Opoznienie", 10.0);
        // Jeśli masz elytrę na klatce, włącza lot ślizgowy (prawdziwe latanie zamiast skakania)
        bools.put("AutoElytra", true);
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

        // Działa w powietrzu poza wodą i lawą (skocz, żeby zacząć)
        if (mc.player.isOnGround() || mc.player.isTouchingWater() || mc.player.isInLava()) return;

        // Opcjonalnie: automatyczne otwarcie elytry, żeby lecieć jak po Riptide w locie
        if (bool("AutoElytra") && !mc.player.isGliding()) {
            ItemStack chest = mc.player.getEquippedStack(EquipmentSlot.CHEST);
            if (chest.isOf(Items.ELYTRA)) {
                mc.player.startGliding();
                mc.getNetworkHandler().sendPacket(
                    new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.START_FALL_FLYING)
                );
            }
        }

        Hand hand = main.isOf(Items.TRIDENT) ? Hand.MAIN_HAND : Hand.OFF_HAND;
        mc.player.swingHand(hand);

        // Kierunek patrzenia dokładnie jak przy Riptide
        Vec3d look = mc.player.getRotationVec(1.0F);
        double speed = num("Sila");

        // Nadajemy płynny pęd w stronę celownika (bez sztucznego podbijania w górę jak przy skoku)
        Vec3d currentVel = mc.player.getVelocity();
        double vx = look.x * speed;
        double vy = look.y * speed * 0.85;
        double vz = look.z * speed;

        // Łagodniejsze nadpisanie prędkości zmniejsza ryzyko cofania przez serwer/antycheat
        mc.player.setVelocity(
            currentVel.x * 0.25 + vx * 0.75,
            currentVel.y * 0.25 + vy * 0.75,
            currentVel.z * 0.25 + vz * 0.75
        );
        mc.player.velocityModified = true;

        cd = Math.max(2, (int) num("Opoznienie"));
    }
}