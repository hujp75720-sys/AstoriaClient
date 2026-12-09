package pl.astoria.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import pl.astoria.module.AutoRynek;

public class AutoRynekScreen extends Screen {

    private final Screen parent;
    private final String itemName;
    private TextFieldWidget priceField;
    private String error = "";

    public AutoRynekScreen(Screen parent, String itemName) {
        super(Text.literal("AutoRynek"));
        this.parent = parent;
        this.itemName = itemName;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;

        priceField = new TextFieldWidget(this.textRenderer, cx - 100, cy - 10, 200, 20, Text.literal("Max cena"));
        priceField.setMaxLength(32);
        priceField.setPlaceholder(Text.literal("np. 1.5k, 2mln, 500000"));
        if (AutoRynek.maxPrice > 0) {
            priceField.setText(String.valueOf((long) AutoRynek.maxPrice));
        }
        addDrawableChild(priceField);
        setInitialFocus(priceField);

        addDrawableChild(ButtonWidget.builder(Text.literal("Start"), b -> start())
                .dimensions(cx - 100, cy + 20, 98, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Anuluj"), b -> close())
                .dimensions(cx + 2, cy + 20, 98, 20).build());
    }

    private void start() {
        double price = AutoRynek.parseUserInput(priceField.getText());
        if (price <= 0) {
            error = "Niepoprawna cena!";
            return;
        }
        AutoRynek.targetItemName = itemName;
        AutoRynek.maxPrice = price;
        AutoRynek.activeSnipe = true;
        close();
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(parent);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) { // Enter
            start();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context);
        int cx = this.width / 2;
        int cy = this.height / 2;
        context.drawCenteredTextWithShadow(this.textRenderer, "AutoRynek", cx, cy - 55, 0xFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer, "Przedmiot: " + itemName, cx, cy - 35, 0xAAAAAA);
        context.drawCenteredTextWithShadow(this.textRenderer, "Maksymalna cena:", cx, cy - 22, 0xFFFFFF);
        if (!error.isEmpty()) {
            context.drawCenteredTextWithShadow(this.textRenderer, error, cx, cy + 48, 0xFF5555);
        }
        super.render(context, mouseX, mouseY, delta);
    }
}