package pl.astoria;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import pl.astoria.module.Module;

import java.util.ArrayList;
import java.util.List;

public class Hud {
    public static int x = 8, y = 8, w = 130, h = 30;
    private static final int ACC = 0xFFA855F7;

    public static String keyName(int key) {
        if (key < 0) return "-";
        return InputUtil.fromKeyCode(key, -1).getLocalizedText().getString().toUpperCase();
    }

    public static void render(DrawContext g, boolean editing) {
        MinecraftClient mc = MinecraftClient.getInstance();
        List<Module> list = new ArrayList<>();
        for (Module m : AstoriaClient.modules.all) if (editing || m.enabled) list.add(m);
        int rowH = 16;
        w = 130;
        h = 24 + list.size() * rowH + 2;
        if (list.isEmpty()) h = 24;
        g.fill(x, y, x + w, y + h, 0xC0121018);
        g.fill(x, y, x + w, y + 1, ACC);
        g.drawText(mc.textRenderer, "Keybinds", x + 8, y + 8, 0xFFFFFFFF, true);
        g.fill(x + w - 22, y + 5, x + w - 6, y + 17, 0xFF2A2636);
        g.drawText(mc.textRenderer, "A", x + w - 17, y + 7, ACC, false);
        int ry = y + 22;
        for (Module m : list) {
            g.fill(x + 4, ry, x + w - 4, ry + rowH - 2, 0xFF1C1826);
            g.fill(x + 8, ry + 4, x + 14, ry + 10, m.enabled ? ACC : 0xFF4B4660);
            g.drawText(mc.textRenderer, m.name, x + 20, ry + 3, 0xFFFFFFFF, false);
            String k = keyName(m.key);
            int kw = mc.textRenderer.getWidth(k) + 8;
            g.fill(x + w - 8 - kw, ry + 1, x + w - 8, ry + rowH - 3, 0xFF2A2636);
            g.drawText(mc.textRenderer, k, x + w - 8 - kw + 4, ry + 3, 0xFFC4B5FD, false);
            ry += rowH;
        }
    }
}
