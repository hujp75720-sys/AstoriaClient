package pl.astoria.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import pl.astoria.ConfigManager;

public class ConfigScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget name;
    private String status = "";

    public ConfigScreen(Screen parent) { super(Text.literal("Configi")); this.parent = parent; }

    @Override
    protected void init() {
        int cx = width / 2;
        name = new TextFieldWidget(textRenderer, cx - 100, 60, 200, 20, Text.literal("nazwa"));
        name.setText("moj-config");
        addDrawableChild(name);
        addDrawableChild(ButtonWidget.builder(Text.literal("Zapisz"), b ->
                status = ConfigManager.save(name.getText().trim()) ? "Zapisano: " + name.getText() : "Blad zapisu").dimensions(cx - 100, 90, 98, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Wczytaj"), b ->
                status = ConfigManager.load(name.getText().trim()) ? "Wczytano: " + name.getText() : "Nie znaleziono configu").dimensions(cx + 2, 90, 98, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Kopiuj kod (wyslij komus)"), b -> {
            client.keyboard.setClipboard(ConfigManager.export());
            status = "Kod skopiowany do schowka - wklej go znajomemu";
        }).dimensions(cx - 100, 125, 200, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Importuj kod ze schowka"), b ->
                status = ConfigManager.importCode(client.keyboard.getClipboard()) ? "Config zaimportowany" : "Niepoprawny kod").dimensions(cx - 100, 150, 200, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Wroc"), b -> client.setScreen(parent)).dimensions(cx - 40, height - 30, 80, 20).build());
    }

    @Override
    public void render(DrawContext g, int mx, int my, float d) {
        renderBackground(g);
        g.drawCenteredTextWithShadow(textRenderer, "Configi AstoriaClient", width / 2, 30, 0xFFA855F7);
        g.drawCenteredTextWithShadow(textRenderer, status, width / 2, 185, 0xFFFFD166);
        g.drawCenteredTextWithShadow(textRenderer, "Pliki: .minecraft/astoria/configs/", width / 2, 205, 0xFF8F88A0);
        super.render(g, mx, my, d);
    }
}
