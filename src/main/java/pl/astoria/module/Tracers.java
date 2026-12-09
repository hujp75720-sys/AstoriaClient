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
        nums.put("Grubosc", 1.5); // opcjonalnie
    }

    @Override
    public void onHud(DrawContext g, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;

        int w = mc.getWindow().getScaledWidth();
        int h = mc.getWindow().getScaledHeight();
        double cx = w / 2.0;
        double cy = h / 2.0;
        double sy = num("Od dolu") > 0 ? h - 2 : cy;

        Matrix4f mat = g.getMatrices().peek().getPositionMatrix();

        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.lineWidth((float) num("Grubosc")); // grubość linii

        BufferBuilder b = Tessellator.getInstance().getBuffer();
        b.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);

        boolean any = false;

        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;

            double dist = p.distanceTo(mc.player);
            if (dist > num("Zasieg")) continue;

            double[] pr = Proj.project(p.getLerpedPos(td).add(0, p.getHeight() / 2, 0));
            double dx = pr[3], dy = pr[4];

            // punkt na krawędzi ekranu
            double t = Math.min(1.0, Math.min(
                    (cx - 4) / Math.max(1e-6, Math.abs(dx)),
                    (cy - 4) / Math.max(1e-6, Math.abs(dy))
            ));

            float ex = (float) (cx + dx * t);
            float ey = (float) (cy + dy * t);

            float far = (float) Math.min(1.0, dist / 80.0);
            float r = 1f, gr = 0.25f + 0.4f * far, bl = 0.35f + 0.65f * far;

            if (pl.astoria.Friends.is(p.getName().getString())) {
                r = 0.3f;
                gr = 1f;
                bl = 0.45f;
            }

            // początek linii
            b.vertex(mat, (float) cx, (float) sy, 0).color(r, gr, bl, 1f).next();
            // koniec linii
            b.vertex(mat, ex, ey, 0).color(r, gr, bl, 1f).next();

            any = true;
        }

        if (any) {
            Tessellator.getInstance().draw();
        } else {
            b.end();
        }

        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.lineWidth(1.0f);
    }
}