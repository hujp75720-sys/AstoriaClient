package pl.astoria.module;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import pl.astoria.AstoriaClient;
import pl.astoria.Proj;

import java.util.*;

public class XRay extends Module {
    private double prevGamma = 1.0;
    private Set<Block> set = new HashSet<>();
    private final List<BlockPos> found = new ArrayList<>();
    private int tick = 0;

    public XRay() {
        super("X-Ray", "Pokazuje tylko wybrane bloki", "Render");
        usesBlocks = true;
        nums.put("Zasieg", 16.0);
        nums.put("Woda", 1.0);
        nums.put("Lawa", 1.0);
        for (String s : new String[]{"diamond_ore", "deepslate_diamond_ore", "iron_ore", "gold_ore",
                "emerald_ore", "ancient_debris", "redstone_ore", "lapis_ore", "coal_ore"})
            blocks.add("minecraft:" + s);
        rebuild();
    }

    public void rebuild() {
        Set<Block> s = new HashSet<>();
        for (String id : blocks) s.add(Registries.BLOCK.get(new Identifier(id)));
        set = s;
    }

    public boolean visible(Block b) { return set.contains(b); }

    @Override public void onEnable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options != null) { prevGamma = mc.options.getGamma().getValue(); mc.options.getGamma().setValue(16.0); }
        reload();
    }
    @Override public void onDisable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options != null) mc.options.getGamma().setValue(Math.min(prevGamma, 1.0));
        found.clear();
        reload();
    }
    public static void reload() {
        if (AstoriaClient.modules != null) AstoriaClient.modules.xray.rebuild();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.worldRenderer != null) mc.worldRenderer.reload();
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (++tick % 10 != 0) return;
        int r = (int) Math.max(4, Math.min(32, num("Zasieg")));
        BlockPos c = mc.player.getBlockPos();
        BlockPos.Mutable m = new BlockPos.Mutable();
        List<BlockPos> res = new ArrayList<>();
        for (int x = -r; x <= r; x++)
            for (int y = -r; y <= r; y++)
                for (int z = -r; z <= r; z++) {
                    m.set(c.getX() + x, c.getY() + y, c.getZ() + z);
                    if (set.contains(mc.world.getBlockState(m).getBlock())) res.add(m.toImmutable());
                }
        res.sort(Comparator.comparingDouble(p -> p.getSquaredDistance(mc.player.getPos())));
        found.clear();
        for (int i = 0; i < Math.min(24, res.size()); i++) found.add(res.get(i));
    }

    private static void line(BufferBuilder b, Matrix4f m, double x1, double y1, double z1, double x2, double y2, double z2) {
        b.vertex(m, (float) x1, (float) y1, (float) z1).color(0.25f, 0.55f, 1f, 1f).next();
        b.vertex(m, (float) x2, (float) y2, (float) z2).color(0.25f, 0.55f, 1f, 1f).next();
    }

    @Override
    public void onRender(WorldRenderContext ctx) {
        if (found.isEmpty()) return;
        Vec3d cam = ctx.camera().getPos();
        Matrix4f mat = ctx.matrixStack().peek().getPositionMatrix();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.lineWidth(2f);
        BufferBuilder b = Tessellator.getInstance().getBuffer();
        b.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
        for (BlockPos p : found) {
            double x0 = p.getX() - cam.x, y0 = p.getY() - cam.y, z0 = p.getZ() - cam.z;
            double x1 = x0 + 1, y1 = y0 + 1, z1 = z0 + 1;
            line(b, mat, x0, y0, z0, x1, y0, z0); line(b, mat, x1, y0, z0, x1, y0, z1);
            line(b, mat, x1, y0, z1, x0, y0, z1); line(b, mat, x0, y0, z1, x0, y0, z0);
            line(b, mat, x0, y1, z0, x1, y1, z0); line(b, mat, x1, y1, z0, x1, y1, z1);
            line(b, mat, x1, y1, z1, x0, y1, z1); line(b, mat, x0, y1, z1, x0, y1, z0);
            line(b, mat, x0, y0, z0, x0, y1, z0); line(b, mat, x1, y0, z0, x1, y1, z0);
            line(b, mat, x1, y0, z1, x1, y1, z1); line(b, mat, x0, y0, z1, x0, y1, z1);
        }
        Tessellator.getInstance().draw();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    @Override
    public void onHud(DrawContext g, float td) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int w = mc.getWindow().getScaledWidth(), h = mc.getWindow().getScaledHeight();
        for (BlockPos p : found) {
            Vec3d center = Vec3d.ofCenter(p);
            double[] pr = Proj.project(center);
            if (pr[2] < 0.05 || pr[0] < 0 || pr[0] > w || pr[1] < 0 || pr[1] > h) continue;
            String t = (int) mc.player.getEyePos().distanceTo(center) + "m";
            g.drawText(mc.textRenderer, t, (int) pr[0] - mc.textRenderer.getWidth(t) / 2, (int) pr[1] - 14, 0xFF7DB4FF, true);
        }
    }
}
