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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ClickGui extends Screen {
    private static final int ACC = 0xFFA855F7, EDGE = 0xFF8B6BE0, BG = 0xFF181820, SIDE = 0xFF121218,
            CARD = 0xFF211F2C, SEL = 0xFF2B2640;
    private static final String[] CATS = {"Combat", "Render", "Utility"};
    private static final net.minecraft.util.Identifier LOGO = new net.minecraft.util.Identifier("astoria", "icon.png");
    private static int cat = 0;
    private int x, y, pw = 460, ph = 280, sw = 120;
    private Module listening = null;

    private boolean searching = false;
    private final StringBuilder query = new StringBuilder();
    private final Map<Module, Float> anims = new HashMap<>();

    public ClickGui() { super(Text.literal("AstoriaClient")); }

    private List<Module> list() {
        List<Module> l = new ArrayList<>();
        String q = query.toString().toLowerCase();
        for (Module m : AstoriaClient.modules.all) {
            if (!q.isEmpty()) {
                if (m.name.toLowerCase().contains(q)) l.add(m);
            } else if (m.category.equals(CATS[cat])) l.add(m);
        }
        return l;
    }

    private static int lerp(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int gr = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (gr << 8) | bl;
    }

    private void toggleSwitch(DrawContext g, int tx, int ty, float a) {
        int w = 28, h = 14;
        Ui.rr(g, tx, ty, tx + w, ty + h, 7, lerp(0xFF2E2B3B, 0xFF9D5CF6, a));
        int kx = tx + 2 + (int) (14 * a);
        Ui.rr(g, kx, ty + 2, kx + 10, ty + 12, 5, 0xFFFFFFFF);
    }

    private void sideItem(DrawContext g, String name, int ry, boolean sel) {
        if (sel) {
            Ui.glow(g, x + 8, ry, x + sw - 8, ry + 24, 5, 0xA855F7);
            Ui.rrBorder(g, x + 8, ry, x + sw - 8, ry + 24, 5, EDGE, SEL);
            Ui.rr(g, x + sw - 18, ry + 10, x + sw - 14, ry + 14, 2, ACC);
        }
        Icons.draw(g, name, x + 14, ry + 6, 0xFFC4B5FD);
        g.drawText(textRenderer, name, x + 32, ry + 8, sel ? 0xFFFFFFFF : 0xFFB0A9C0, false);
    }

    private int sbX1() { return x + pw - 14 - 130; }
    private int sbY1() { return y + 9; }
    private int sbX2() { return x + pw - 14; }
    private int sbY2() { return y + 27; }

    @Override
    public void render(DrawContext g, int mx, int my, float d) {
        MinecraftClient mc = MinecraftClient.getInstance();
        x = (width - pw) / 2; y = (height - ph) / 2;
        Ui.glow(g, x, y, x + pw, y + ph, 8, 0xA855F7);
        Ui.rrBorder(g, x, y, x + pw, y + ph, 8, EDGE, BG);
        Ui.rr(g, x + 1, y + 1, x + sw, y + ph - 1, 7, SIDE);
        g.fill(x + sw - 8, y + 1, x + sw, y + ph - 1, SIDE);

        g.drawTexture(LOGO, x + 10, y + 10, 24, 24, 0f, 0f, 128, 128, 128, 128);
        g.drawText(textRenderer, "Astoria", x + 42, y + 12, 0xFFFFFFFF, true);
        g.drawText(textRenderer, "1.20.1", x + 42, y + 24, 0xFF8F88A0, false);

        boolean inSearch = query.length() > 0;
        for (int i = 0; i < CATS.length; i++) sideItem(g, CATS[i], y + 46 + i * 28, i == cat && !inSearch);
        int by = y + 46 + CATS.length * 28 + 6;
        g.fill(x + 12, by - 4, x + sw - 12, by - 3, 0xFF2A2636);
        sideItem(g, "Configi", by, false);
        sideItem(g, "Interfejs", by + 28, false);
        sideItem(g, "Znajomi", by + 56, false);

        var tex = mc.player != null ? mc.player.getSkinTexture() : null;
        if (tex != null) {
            g.drawTexture(tex, x + 10, y + ph - 34, 24, 24, 8f, 8f, 8, 8, 64, 64);
            g.drawTexture(tex, x + 10, y + ph - 34, 24, 24, 40f, 8f, 8, 8, 64, 64);
        }
        g.drawText(textRenderer, mc.getSession().getUsername(), x + 40, y + ph - 32, 0xFFFFFFFF, false);
        g.drawText(textRenderer, "Astoria Client", x + 40, y + ph - 21, 0xFFA78BFA, false);

        int cx = x + sw + 14;
        String crumb = inSearch ? "Astoria  >  Szukaj" : "Astoria  >  " + CATS[cat];
        g.drawText(textRenderer, crumb, cx, y + 14, 0xFF8F88A0, false);

        int sx1 = sbX1(), sy1 = sbY1(), sx2 = sbX2(), sy2 = sbY2();
        if (searching) Ui.glow(g, sx1, sy1, sx2, sy2, 6, 0xA855F7);
        Ui.rrBorder(g, sx1, sy1, sx2, sy2, 6, searching ? ACC : 0xFF3A3550, 0xFF1A1826);
        if (query.length() == 0 && !searching) {
            g.drawText(textRenderer, "Szukaj... Ctrl+F", sx1 + 8, sy1 + 5, 0xFF6F6A80, false);
        } else {
            String shown = query.toString();
            while (textRenderer.getWidth(shown) > (sx2 - sx1 - 16) && shown.length() > 0) shown = shown.substring(1);
            boolean blink = searching && (System.currentTimeMillis() / 500) % 2 == 0;
            g.drawText(textRenderer, shown + (blink ? "_" : ""), sx1 + 8, sy1 + 5, 0xFFFFFFFF, false);
        }

        List<Module> mods = list();
        int active = 0;
        int ry = y + 34;
        for (Module m : mods) {
            if (m.enabled) active++;

            float a = anims.getOrDefault(m, m.enabled ? 1f : 0f);
            float t = m.enabled ? 1f : 0f;
            a += (t - a) * 0.25f;
            if (Math.abs(t - a) < 0.01f) a = t;
            anims.put(m, a);

            if (m.enabled) Ui.rrBorder(g, cx, ry, x + pw - 14, ry + 28, 5, 0xFF6D4FC2, CARD);
            else Ui.rr(g, cx, ry, x + pw - 14, ry + 28, 5, CARD);
            Icons.draw(g, m.name, cx + 10, ry + 8, 0xFFC4B5FD);
            g.drawText(textRenderer, m.name, cx + 30, ry + 10, m.enabled ? 0xFFFFFFFF : 0xFFB0A9C0, false);

            String k = listening == m ? "..." : Hud.keyName(m.key);
            int kw = Math.max(26, textRenderer.getWidth(k) + 12);
            int kx = x + pw - 14 - 8 - kw;
            if (listening == m) Ui.glow(g, kx, ry + 5, kx + kw, ry + 23, 4, 0xA855F7);
            Ui.rrBorder(g, kx, ry + 5, kx + kw, ry + 23, 4, listening == m ? ACC : EDGE, 0xFF1A1826);
            g.drawText(textRenderer, k, kx + (kw - textRenderer.getWidth(k)) / 2, ry + 10, 0xFFFFFFFF, false);

            toggleSwitch(g, kx - 10 - 28, ry + 7, a);
            ry += 34;
        }

        String foot = mods.size() + " modułów  •  " + active + " aktywne";
        g.fill(x + sw + 1, y + ph - 22, x + pw - 1, y + ph - 21, 0xFF2A2636);
        g.drawText(textRenderer, foot, x + pw - 14 - textRenderer.getWidth(foot), y + ph - 14, 0xFF8F88A0, false);

        super.render(g, mx, my, d);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        listening = null;

        if (mx >= sbX1() && mx <= sbX2() && my >= sbY1() && my <= sbY2()) {
            searching = true;
            return true;
        }
        searching = false;

        for (int i = 0; i < CATS.length; i++) {
            int ry = y + 46 + i * 28;
            if (mx >= x + 8 && mx <= x + sw - 8 && my >= ry && my <= ry + 24) {
                cat = i;
                query.setLength(0);
                return true;
            }
        }
        int by = y + 46 + CATS.length * 28 + 6;
        if (mx >= x + 8 && mx <= x + sw - 8) {
            if (my >= by && my <= by + 24) { client.setScreen(new ConfigScreen(this)); return true; }
            if (my >= by + 28 && my <= by + 52) { client.setScreen(new HudEditor()); return true; }
            if (my >= by + 56 && my <= by + 80) { client.setScreen(new FriendsScreen(this)); return true; }
        }
        int cx = x + sw + 14, ry = y + 34;
        for (Module m : list()) {
            if (mx >= cx && mx <= x + pw - 14 && my >= ry && my <= ry + 28) {
                String k = Hud.keyName(m.key);
                int kw = Math.max(26, textRenderer.getWidth(k) + 12);
                int kx = x + pw - 14 - 8 - kw;
                if (mx >= kx && mx <= kx + kw) { if (btn == 1) m.key = -1; else listening = m; }
                else if (btn == 0) m.toggle();
                else if (btn == 1) client.setScreen(new SettingsScreen(this, m));
                return true;
            }
            ry += 34;
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean charTyped(char chr, int mods) {
        if (searching && chr >= 32 && chr != 127) {
            if (query.length() < 24) query.append(chr);
            return true;
        }
        return super.charTyped(chr, mods);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_F && (mods & GLFW.GLFW_MOD_CONTROL) != 0) {
            searching = true;
            listening = null;
            return true;
        }
        if (searching) {
            if (key == GLFW.GLFW_KEY_ESCAPE) { searching = false; query.setLength(0); }
            else if (key == GLFW.GLFW_KEY_ENTER) searching = false;
            else if (key == GLFW.GLFW_KEY_BACKSPACE && query.length() > 0) query.deleteCharAt(query.length() - 1);
            return true;
        }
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