package pl.astoria.module;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public class Tracers extends Module {
    public Tracers() {
        super("Tracers", "Linie do graczy");
        nums.put("Zasieg", 128.0);
    }

    @Override
    public void onRender(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        Vec3d cam = ctx.camera().getPos();
        Matrix4f mat = ctx.matrixStack().peek().getPositionMatrix();
        float yaw = (float) Math.toRadians(ctx.camera().getYaw());
        float pitch = (float) Math.toRadians(ctx.camera().getPitch());
        Vec3d start = new Vec3d(0, 0, 1).rotateX(-pitch).rotateY(-yaw);

        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.lineWidth(1.8f);
        BufferBuilder b = Tessellator.getInstance().getBuffer();
        b.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof PlayerEntity) || e == mc.player) continue;
            if (e.distanceTo(mc.player) > num("Zasieg")) continue;
            Vec3d p = e.getLerpedPos(ctx.tickDelta()).add(0, e.getHeight() / 2, 0).subtract(cam);
            float d = Math.min(1f, e.distanceTo(mc.player) / 64f);
            b.vertex(mat, (float) start.x, (float) start.y, (float) start.z).color(0.7f, 0.3f, 1f, 1f).next();
            b.vertex(mat, (float) p.x, (float) p.y, (float) p.z).color(1f, 1f - d, 1f - d, 1f).next();
        }
        Tessellator.getInstance().draw();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }
}
