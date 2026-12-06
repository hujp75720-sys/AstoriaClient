package pl.astoria.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import pl.astoria.AstoriaClient;
import pl.astoria.module.Module;

import java.util.List;

public class ClickGui extends Screen {
    private static final int ACC = 0xFFA855F7, BG = 0xE0121018, CARD = 0xFF1C1826, OFF = 0xFF3A3448;
    private int x, y, w = 360, h;
    private int scroll = 0;

    public ClickGui() { super(Text.literal("AstoriaClient")); }

    private List<Module> mods() { return AstoriaClient.modules.all; }

    @Override
    public void render(DrawContext g, int mx, int my, float d) {
        h = Math.min(height - 40, 60 + mods().size() * 44 + 40);
        x = (width - w) / 2; y = (height - h) / 2;
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, ACC);
        g.fill(x, y, x + w, y + h, BG);
        g.drawText(textRenderer, "ASTORIA", x + 14, y + 12, ACC, true);
        g.drawText(textRenderer, "Client 1.20.1", x + 14 + 52, y + 12, 0xFF9A93AA, false);
        // przycisk configow
        g.fill(x + w - 74, y + 8, x + w - 10, y + 24, CARD);
        g.drawText(textRenderer, "Configi", x + w - 56, y + 12, 0xFFFFFFFF, false);

        int cy = y + 36 + scroll;
        g.enableScissor(x, y + 32, x + w, y + h - 4);
        for (Module m : mods()) {
            g.fill(x + 10, cy, x + w - 10, cy + 38, CARD);
            g.drawText(textRenderer, m.name, x + 20, cy + 8, 0xFFFFFFFF, false);
            g.drawText(textRenderer, m.description, x + 20, cy + 21, 0xFF8F88A0, false);
            int tx = x + w - 52;
            g.fill(tx, cy + 12, tx + 30, cy + 26, m.enabled ? ACC : OFF);
            int kx = m.enabled ? tx + 17 : tx + 2;
            g.fill(kx, cy + 14, kx + 11, cy + 24, 0xFFFFFFFF);
            cy += 44;
        }
        g.disableScissor();
        g.drawText(textRenderer, "LPM wlacz/wylacz | PPM ustawienia", x + 14, y + h - 12, 0xFF6F6880, false);
        super.render(g, mx, my, d);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (mx >= x + w - 74 && mx <= x + w - 10 && my >= y + 8 && my <= y + 24) {
            client.setScreen(new ConfigScreen(this));
            return true;
        }
        int cy = y + 36 + scroll;
        for (Module m : mods()) {
            if (mx >= x + 10 && mx <= x + w - 10 && my >= cy && my <= cy + 38 && my > y + 32 && my < y + h - 4) {
                if (btn == 0) m.toggle();
                else if (btn == 1) client.setScreen(new SettingsScreen(this, m));
                return true;
            }
            cy += 44;
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        int max = Math.max(0, mods().size() * 44 + 40 - (h - 36));
        scroll = Math.max(-max, Math.min(0, scroll + (int) (amount * 14)));
        return true;
    }

    @Override public boolean shouldPause() { return false; }
}
