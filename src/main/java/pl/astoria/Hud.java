package pl.astoria;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import pl.astoria.gui.Icons;
import pl.astoria.gui.Ui;
import pl.astoria.module.Module;

import java.util.ArrayList;
import java.util.List;

public class Hud {
    public static int x = 8, y = 8, w = 170, h = 30;
    public static float scale = 1f;

    public static String keyName(int key) {
        if (key < 0) return "BRAK";
        return InputUtil.fromKeyCode(key, -1).getLocalizedText().getString().toUpperCase();
    }

    public static int sw() { return (int) (w * scale); }
    public static int sh() { return (int) (h * scale); }

    public static void render(DrawContext g, boolean editing) {
        MinecraftClient mc = MinecraftClient.getInstance();
        List<Module> list = new ArrayList<>();
        for (Module m : AstoriaClient.modules.all) if (editing || m.enabled || m.key >= 0) list.add(m);
        int rowH = 24;
        w = 170;
        h = list.isEmpty() ? 28 : 30 + list.size() * rowH + 2;
        g.getMatrices().push();
        g.getMatrices().translate(x, y, 0);
        g.getMatrices().scale(scale, scale, 1f);
        Ui.glow(g, 0, 0, w, h, 6, 0xA855F7);
        Ui.rrBorder(g, 0, 0, w, h, 6, 0xFF6D4FC2, 0xF0191722);
        g.drawText(mc.textRenderer, "KEYBINDS", 10, 11, 0xFFFFFFFF, true);
        int ry = 26;
        for (Module m : list) {
            Ui.rr(g, 6, ry, w - 6, ry + rowH - 3, 4, 0xFF2A2833);
            Icons.draw(g, m.name, 11, ry + 4, 0xFFC4B5FD);
            g.drawText(mc.textRenderer, m.name, 28, ry + 6, 0xFFFFFFFF, false);
            int right = w - 10;
            if (m.key >= 0) {
                String k = keyName(m.key);
                int kw = Math.max(18, mc.textRenderer.getWidth(k) + 10);
                Ui.rrBorder(g, right - kw, ry + 2, right, ry + rowH - 5, 3, 0xFF8B6BE0, 0xFF1D1B28);
                g.drawText(mc.textRenderer, k, right - kw + (kw - mc.textRenderer.getWidth(k)) / 2, ry + 6, 0xFFFFFFFF, false);
                right -= kw + 6;
            }
            String st = m.enabled ? "ON" : "OFF";
            g.drawText(mc.textRenderer, st, right - mc.textRenderer.getWidth(st), ry + 6, m.enabled ? 0xFF5BE35B : 0xFFFF6B6B, false);
            ry += rowH;
        }
        g.getMatrices().pop();
    }
}
