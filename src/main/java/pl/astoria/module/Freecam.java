package pl.astoria.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;

public class Freecam extends Module {
    public double x, y, z, px, py, pz;

    public Freecam() {
        super("Freecam", "Latajaca kamera, postac stoi w miejscu", "Render");
        nums.put("Predkosc", 1.0);
    }

    public Vec3d pos(float delta) {
        return new Vec3d(px + (x - px) * delta, py + (y - py) * delta, pz + (z - pz) * delta);
    }

    @Override
    public void onEnable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.gameRenderer == null || mc.player == null) return;
        Vec3d p = mc.gameRenderer.getCamera().getPos();
        x = px = p.x; y = py = p.y; z = pz = p.z;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        px = x; py = y; pz = z;
        if (mc.currentScreen != null) return;
        double sp = num("Predkosc") * 0.5;
        Vec3d look = Vec3d.fromPolar(mc.player.getPitch(), mc.player.getYaw());
        Vec3d right = look.crossProduct(new Vec3d(0, 1, 0)).normalize();
        Vec3d mv = Vec3d.ZERO;
        if (mc.options.forwardKey.isPressed()) mv = mv.add(look);
        if (mc.options.backKey.isPressed()) mv = mv.subtract(look);
        if (mc.options.rightKey.isPressed()) mv = mv.add(right);
        if (mc.options.leftKey.isPressed()) mv = mv.subtract(right);
        if (mc.options.jumpKey.isPressed()) mv = mv.add(0, 1, 0);
        if (mc.options.sneakKey.isPressed()) mv = mv.subtract(0, 1, 0);
        if (mv.lengthSquared() > 0) mv = mv.normalize().multiply(sp);
        x += mv.x; y += mv.y; z += mv.z;
    }
}
