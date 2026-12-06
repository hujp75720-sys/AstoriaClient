package pl.astoria.module;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public class Hitboxes extends Module {
    public Hitboxes() {
        super("Hitboxy", "Powieksza hitboxy graczy", "Combat");
        nums.put("Rozmiar", 0.4);
    }

    @Override
    public void onRender(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || ctx.consumers() == null) return;
        MatrixStack m = ctx.matrixStack();
        Vec3d cam = ctx.camera().getPos();
        VertexConsumer vc = ctx.consumers().getBuffer(RenderLayer.getLines());
        m.push();
        m.translate(-cam.x, -cam.y, -cam.z);
        for (Entity e : mc.world.getEntities()) {
            if (!(e instanceof PlayerEntity) || e == mc.player) continue;
            Vec3d off = e.getLerpedPos(ctx.tickDelta()).subtract(e.getPos());
            Box b = e.getBoundingBox().offset(off).expand(num("Rozmiar"));
            WorldRenderer.drawBox(m, vc, b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, 0.66f, 0.33f, 0.97f, 1f);
        }
        m.pop();
        if (ctx.consumers() instanceof VertexConsumerProvider.Immediate imm) imm.draw(RenderLayer.getLines());
    }
}
