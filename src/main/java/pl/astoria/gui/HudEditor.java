package pl.astoria.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import pl.astoria.ConfigManager;
import pl.astoria.Hud;

public class HudEditor extends Screen {
    private boolean drag = false;
    private int ox, oy;

    public HudEditor() { super(Text.literal("HUD")); }

    @Override
    public void render(DrawContext g, int mx, int my, float d) {
        g.fill(0, 0, width, height, 0x66000000);
        Hud.x = Math.max(0, Math.min(width - Hud.sw(), Hud.x));
        Hud.y = Math.max(0, Math.min(height - Hud.sh(), Hud.y));
        Hud.render(g, true);
        g.drawCenteredTextWithShadow(textRenderer, "Przeciagnij panel myszka, kolko = rozmiar, ESC = zapisz", width / 2, height - 24, 0xFFC4B5FD);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        if (mx >= Hud.x && mx <= Hud.x + Hud.sw() && my >= Hud.y && my <= Hud.y + Hud.sh()) {
            drag = true; ox = (int) mx - Hud.x; oy = (int) my - Hud.y; return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int b, double dx, double dy) {
        if (drag) { Hud.x = (int) mx - ox; Hud.y = (int) my - oy; return true; }
        return false;
    }

    @Override public boolean mouseReleased(double mx, double my, int b) { drag = false; return true; }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        Hud.scale = Math.max(0.5f, Math.min(2.0f, Math.round((Hud.scale + (float) amount * 0.1f) * 10f) / 10f));
        return true;
    }

    @Override public void removed() { ConfigManager.save("default"); }
    @Override public boolean shouldPause() { return false; }
}
