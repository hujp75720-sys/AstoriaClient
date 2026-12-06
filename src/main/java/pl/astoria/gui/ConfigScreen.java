package pl.astoria.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import pl.astoria.ConfigManager;

public class ConfigScreen extends Screen {
    private final Screen parent;
    private String status = "";
    private int px, py, pw = 280, ph = 150;

    public ConfigScreen(Screen parent) { super(Text.literal("Configi")); this.parent = parent; }

    @Override
    public void render(DrawContext g, int mx, int my, float d) {
        renderBackground(g);
        px = (width - pw) / 2; py = (height - ph) / 2;
        Ui.glow(g, px, py, px + pw, py + ph, 8, 0xA855F7);
        Ui.rrBorder(g, px, py, px + pw, py + ph, 8, 0xFF8B6BE0, 0xFF181820);
        g.drawCenteredTextWithShadow(textRenderer, "Configi", px + pw / 2, py + 12, 0xFFFFFFFF);
        Ui.btn(g, textRenderer, px + 20, py + 34, pw - 40, 24, "Wygeneruj config", mx, my);
        Ui.btn(g, textRenderer, px + 20, py + 64, pw - 40, 24, "Wklej config", mx, my);
        Ui.btn(g, textRenderer, px + pw / 2 - 35, py + ph - 28, 70, 20, "Wroc", mx, my);
        g.drawCenteredTextWithShadow(textRenderer, status, px + pw / 2, py + 100, 0xFFC4B5FD);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        if (Ui.over((int) mx, (int) my, px + 20, py + 34, pw - 40, 24)) {
            client.keyboard.setClipboard(ConfigManager.export());
            status = "Config skopiowany. Wyslij go komus";
            return true;
        }
        if (Ui.over((int) mx, (int) my, px + 20, py + 64, pw - 40, 24)) {
            String owner = ConfigManager.importCode(client.keyboard.getClipboard());
            status = owner == null ? "Niepoprawny config" : "Config gracza " + owner + " wczytany";
            return true;
        }
        if (Ui.over((int) mx, (int) my, px + pw / 2 - 35, py + ph - 28, 70, 20)) { close(); return true; }
        return super.mouseClicked(mx, my, b);
    }

    @Override public void close() { client.setScreen(parent); }
}
