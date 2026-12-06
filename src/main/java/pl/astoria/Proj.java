package pl.astoria;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Vec3d;

/** Rzutowanie punktu swiata na ekran (wspolrzedne GUI). Zwraca {sx, sy, z, dx, dy}. */
public class Proj {
    public static double[] project(Vec3d pos) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Camera cam = mc.gameRenderer.getCamera();
        int w = mc.getWindow().getScaledWidth(), h = mc.getWindow().getScaledHeight();
        double yaw = Math.toRadians(cam.getYaw()), pitch = Math.toRadians(cam.getPitch());
        Vec3d fwd = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d up = right.crossProduct(fwd);
        double scale = (h / 2.0) / Math.tan(Math.toRadians(AstoriaClient.modules.fov.enabled ? AstoriaClient.modules.fov.num("FOV") : mc.options.getFov().getValue()) / 2.0);
        Vec3d v = pos.subtract(cam.getPos());
        double x = v.dotProduct(right), y = v.dotProduct(up), z = v.dotProduct(fwd);
        double dx, dy;
        if (z > 0.05) { dx = x / z * scale; dy = -y / z * scale; }
        else { double l = Math.max(1e-6, Math.hypot(x, y)); dx = x / l * 100000; dy = -y / l * 100000; }
        return new double[]{w / 2.0 + dx, h / 2.0 + dy, z, dx, dy};
    }
}
