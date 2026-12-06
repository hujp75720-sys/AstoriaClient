package pl.astoria;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import pl.astoria.gui.Ui;
import pl.astoria.module.Module;

import java.util.ArrayList;
import java.util.List;

public class Hud {
    public static int x = 8, y = 8, w = 150, h = 30;
    private static final int ACC = 0xFFA855F7;

    public static String keyName(int key) {
        if (key < 0) return "-";
        return InputUtil.fromKeyCode(key, -1).getLocalizedText().getString().toUpperCase();
    }

    public static void render(DrawContext g, boolean editing) {
        MinecraftClient mc = MinecraftClient.getInstance();
        List<Module> list = new ArrayList<>();
        for (Module m : AstoriaClient.modules.all) if (editing || m.enabled) list.add(m);
        int rowH = 24;
        w = 150;
        h = 30 + list.size() * rowH + 2;
        if (list.isEmpty()) h = 28;
        Ui.glow(g, x, y, x + w, y + h, 6, 0xA855F7);
        Ui.rrBorder(g, x, y, x + w, y + h, 6, 0xFF6D4FC2, 0xF0191722);
        g.drawText(mc.textRenderer, "KEYBINDS", x + 10, y + 11, 0xFFFFFFFF, true);
        int ry = y + 26;
        for (Module m : list) {
            Ui.rr(g, x + 6, ry, x + w - 6, ry + rowH - 3, 4, 0xFF2A2833);
            Ui.item(g, Ui.iconFor(m.name), x + 11, ry + 4, 0.8f);
            g.drawText(mc.textRenderer, m.name, x + 28, ry + 6, m.enabled ? 0xFFFFFFFF : 0xFF8F88A0, false);
            String k = keyName(m.key);
            int kw = Math.max(18, mc.textRenderer.getWidth(k) + 10);
            Ui.rrBorder(g, x + w - 10 - kw, ry + 2, x + w - 10, ry + rowH - 5, 3, 0xFF8B6BE0, 0xFF1D1B28);
            g.drawText(mc.textRenderer, k, x + w - 10 - kw + (kw - mc.textRenderer.getWidth(k)) / 2, ry + 6, 0xFFFFFFFF, false);
            ry += rowH;
        }
    }
}
