package pl.astoria.module;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.entity.player.PlayerEntity;
import org.joml.Matrix4f;
import pl.astoria.Proj;

public class Tracers extends Module {
    public Tracers() {
        super("Tracers", "Linie do graczy", "Render");
        nums.put("Zasieg", 512.0);
        nums.put("Od dolu", 1.0);
    }

    private static void quad(BufferBuilder b, Matrix4f m, float x1, float y1, float x2, float y2, float x3, float y3, float x4, float y4, float r, float g, float bl) {
        b.vertex(m, x1, y1, 0).color(r, g, bl, 1f).next();
        b.vertex(m, x2, y2, 0).color(r, g, bl, 1f).next();
        b.vertex(m, x3, y3, 0).color(r, g, bl, 1f).next();
        b.vertex(m, x4, y4, 0).color(r, g, bl, 1f).next();
    }

    @Override
    public void onHud(DrawContext g, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        int w = mc.getWindow().getScaledWidth(), h = mc.getWindow().getScaledHeight();
        double cx = w / 2.0, cy = h / 2.0;
        double sy = num("Od dolu") > 0 ? h - 2 : cy;
        Matrix4f mat = g.getMatrices().peek().getPositionMatrix();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        BufferBuilder b = Tessellator.getInstance().getBuffer();
        b.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        boolean any = false;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            double dist = p.distanceTo(mc.player);
            if (dist > num("Zasieg")) continue;
            double[] pr = Proj.project(p.getLerpedPos(td).add(0, p.getHeight() / 2, 0));
            double dx = pr[3], dy = pr[4];
            double t = Math.min(1.0, Math.min((cx - 4) / Math.max(1e-6, Math.abs(dx)), (cy - 4) / Math.max(1e-6, Math.abs(dy))));
            float ex = (float) (cx + dx * t), ey = (float) (cy + dy * t);
            float len = (float) Math.max(1e-3, Math.hypot(ex - cx, ey - sy));
            float nx = (float) (-(ey - sy) / len), ny = (float) ((ex - cx) / len);
            float far = (float) Math.min(1.0, dist / 80.0);
            float r = 1f, gr = 0.25f + 0.4f * far, bl = 0.35f + 0.65f * far;
            if (pl.astoria.Friends.is(p.getName().getString())) { r = 0.3f; gr = 1f; bl = 0.45f; }
            quad(b, mat, (float) cx + nx, (float) sy + ny, (float) cx - nx, (float) sy - ny, ex - nx, ey - ny, ex + nx, ey + ny, r, gr, bl);
            quad(b, mat, ex - 3, ey - 3, ex - 3, ey + 3, ex + 3, ey + 3, ex + 3, ey - 3, r, gr, bl);
            any = true;
        }
        if (any) Tessellator.getInstance().draw(); else b.end();
        RenderSystem.disableBlend();
    }
}
