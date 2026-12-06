package pl.astoria.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import pl.astoria.AstoriaClient;
import pl.astoria.ConfigManager;
import pl.astoria.Hud;
import pl.astoria.module.Module;

import java.util.ArrayList;
import java.util.List;

public class ClickGui extends Screen {
    private static final int ACC = 0xFFA855F7, BORDER = 0xFF7C3AED, BG = 0xF2181820, SIDE = 0xFF121218,
            CARD = 0xFF1E1C28, SEL = 0xFF272435, OFF = 0xFF4B4660;
    private static final String[] CATS = {"Combat", "Render", "Utility"};
    private static int cat = 0;
    private int x, y, pw = 450, ph = 270, sw = 116;
    private Module listening = null;

    public ClickGui() { super(Text.literal("AstoriaClient")); }

    private List<Module> list() {
        List<Module> l = new ArrayList<>();
        for (Module m : AstoriaClient.modules.all) if (m.category.equals(CATS[cat])) l.add(m);
        return l;
    }

    @Override
    public void render(DrawContext g, int mx, int my, float d) {
        MinecraftClient mc = MinecraftClient.getInstance();
        x = (width - pw) / 2; y = (height - ph) / 2;
        g.fill(x - 1, y - 1, x + pw + 1, y + ph + 1, BORDER);
        g.fill(x, y, x + pw, y + ph, BG);
        g.fill(x, y, x + sw, y + ph, SIDE);

        g.fill(x + 10, y + 10, x + 28, y + 28, ACC);
        g.drawText(textRenderer, "A", x + 16, y + 15, 0xFFFFFFFF, false);
        g.drawText(textRenderer, "Astoria", x + 35, y + 11, 0xFFFFFFFF, true);
        g.drawText(textRenderer, "1.20.1", x + 35, y + 21, 0xFF8F88A0, false);

        for (int i = 0; i < CATS.length; i++) {
            int ry = y + 42 + i * 22;
            if (i == cat) g.fill(x + 6, ry, x + sw - 6, ry + 20, SEL);
            g.fill(x + 12, ry + 8, x + 16, ry + 12, i == cat ? ACC : OFF);
            g.drawText(textRenderer, CATS[i], x + 24, ry + 6, i == cat ? 0xFFFFFFFF : 0xFFB0A9C0, false);
        }
        int by = y + 42 + CATS.length * 22 + 10;
        g.fill(x + 10, by - 5, x + sw - 10, by - 4, 0xFF2A2636);
        g.drawText(textRenderer, "Configi", x + 24, by + 6, 0xFFB0A9C0, false);
        g.fill(x + 12, by + 8, x + 16, by + 12, OFF);
        g.drawText(textRenderer, "Interfejs", x + 24, by + 28, 0xFFB0A9C0, false);
        g.fill(x + 12, by + 30, x + 16, by + 34, OFF);

        // gracz: glowa + nick
        var tex = mc.player != null ? mc.player.getSkinTexture() : null;
        if (tex != null) {
            g.drawTexture(tex, x + 10, y + ph - 30, 20, 20, 8f, 8f, 8, 8, 64, 64);
            g.drawTexture(tex, x + 10, y + ph - 30, 20, 20, 40f, 8f, 8, 8, 64, 64);
        }
        g.drawText(textRenderer, mc.getSession().getUsername(), x + 36, y + ph - 28, 0xFFFFFFFF, false);
        g.drawText(textRenderer, "Astoria Client", x + 36, y + ph - 17, 0xFF8F88A0, false);

        // tresc
        int cx = x + sw + 12;
        g.drawText(textRenderer, "Astoria  >  " + CATS[cat], cx, y + 12, 0xFF8F88A0, false);
        int ry = y + 30;
        for (Module m : list()) {
            g.fill(cx, ry, x + pw - 12, ry + 30, CARD);
            g.fill(cx + 8, ry + 12, cx + 14, ry + 18, m.enabled ? ACC : OFF);
            g.drawText(textRenderer, m.name, cx + 22, ry + 6, 0xFFFFFFFF, false);
            g.drawText(textRenderer, m.description, cx + 22, ry + 18, 0xFF8F88A0, false);
            String k = listening == m ? "..." : Hud.keyName(m.key);
            int kw = Math.max(26, textRenderer.getWidth(k) + 10);
            int kx = x + pw - 12 - 8 - kw;
            g.fill(kx, ry + 7, kx + kw, ry + 23, listening == m ? ACC : 0xFF2A2636);
            g.drawText(textRenderer, k, kx + (kw - textRenderer.getWidth(k)) / 2, ry + 11, 0xFFFFFFFF, false);
            ry += 36;
        }
        g.drawText(textRenderer, "LPM wlacz | PPM ustawienia | kliknij pole z klawiszem = bind (BACKSPACE = usun)", cx, y + ph - 14, 0xFF6F6880, false);
        super.render(g, mx, my, d);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        listening = null;
        for (int i = 0; i < CATS.length; i++) {
            int ry = y + 42 + i * 22;
            if (mx >= x + 6 && mx <= x + sw - 6 && my >= ry && my <= ry + 20) { cat = i; return true; }
        }
        int by = y + 42 + CATS.length * 22 + 10;
        if (mx >= x + 6 && mx <= x + sw - 6) {
            if (my >= by && my <= by + 20) { client.setScreen(new ConfigScreen(this)); return true; }
            if (my >= by + 22 && my <= by + 42) { client.setScreen(new HudEditor()); return true; }
        }
        int cx = x + sw + 12, ry = y + 30;
        for (Module m : list()) {
            if (mx >= cx && mx <= x + pw - 12 && my >= ry && my <= ry + 30) {
                String k = Hud.keyName(m.key);
                int kw = Math.max(26, textRenderer.getWidth(k) + 10);
                int kx = x + pw - 12 - 8 - kw;
                if (mx >= kx && mx <= kx + kw) listening = m;
                else if (btn == 0) m.toggle();
                else if (btn == 1) client.setScreen(new SettingsScreen(this, m));
                return true;
            }
            ry += 36;
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (listening != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) { }
            else if (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) listening.key = -1;
            else listening.key = key;
            listening = null;
            return true;
        }
        if (AstoriaClient.openGui.matchesKey(key, scan)) {
            if (System.currentTimeMillis() - AstoriaClient.lastOpen < 400) client.setScreen(new HudEditor());
            else close();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override public void removed() { ConfigManager.save("default"); }
    @Override public boolean shouldPause() { return false; }
}
