package pl.astoria.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

public class Tracers extends Module {
    public Tracers() {
        super("Tracers", "Linie do graczy", "Render");
        nums.put("Zasieg", 256.0);
    }

    @Override
    public void onHud(DrawContext g, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        Camera cam = mc.gameRenderer.getCamera();
        int w = mc.getWindow().getScaledWidth(), h = mc.getWindow().getScaledHeight();
        double yaw = Math.toRadians(cam.getYaw()), pitch = Math.toRadians(cam.getPitch());
        Vec3d fwd = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d up = right.crossProduct(fwd);
        double scale = (h / 2.0) / Math.tan(Math.toRadians(mc.options.getFov().getValue()) / 2.0);
        double cx = w / 2.0, cy = h / 2.0;

        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof PlayerEntity) || e == mc.player) continue;
            double dist = e.distanceTo(mc.player);
            if (dist > num("Zasieg")) continue;
            Vec3d v = e.getLerpedPos(td).add(0, e.getHeight() / 2, 0).subtract(cam.getPos());
            double x = v.dotProduct(right), y = v.dotProduct(up), z = v.dotProduct(fwd);
            double dx, dy;
            if (z > 0.05) { dx = x / z * scale; dy = -y / z * scale; }
            else { double l = Math.max(1e-6, Math.hypot(x, y)); dx = x / l * 100000; dy = -y / l * 100000; }
            double t = Math.min(1.0, Math.min((cx - 4) / Math.max(1e-6, Math.abs(dx)), (cy - 4) / Math.max(1e-6, Math.abs(dy))));
            double ex = cx + dx * t, ey = cy + dy * t;
            int steps = (int) Math.min(1500, Math.max(Math.abs(ex - cx), Math.abs(ey - cy)));
            float far = (float) Math.min(1.0, dist / 80.0);
            int r = 255, gr = (int) (60 + 100 * far), b = (int) (80 + 175 * far);
            int color = 0xFF000000 | (r << 16) | (gr << 8) | b;
            for (int i = 0; i <= steps; i++) {
                double f = steps == 0 ? 0 : (double) i / steps;
                int px = (int) (cx + (ex - cx) * f), py = (int) (cy + (ey - cy) * f);
                g.fill(px, py, px + 2, py + 2, color);
            }
            g.fill((int) ex - 2, (int) ey - 2, (int) ex + 3, (int) ey + 3, color);
        }
    }
}
