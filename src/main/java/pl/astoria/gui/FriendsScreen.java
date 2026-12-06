package pl.astoria.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import pl.astoria.ConfigManager;
import pl.astoria.Friends;

public class FriendsScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget field;
    private int px, py, pw = 300, ph = 250;

    public FriendsScreen(Screen parent) { super(Text.literal("Znajomi")); this.parent = parent; }

    @Override
    protected void init() {
        px = (width - pw) / 2; py = (height - ph) / 2;
        field = new TextFieldWidget(textRenderer, px + 14, py + 40, pw - 28 - 64, 18, Text.literal("nick"));
        field.setMaxLength(16);
        field.setPlaceholder(Text.literal("nick gracza"));
        addDrawableChild(field);
    }

    private void add() {
        Friends.add(field.getText());
        field.setText("");
        ConfigManager.save("default");
    }

    @Override
    public void render(DrawContext g, int mx, int my, float d) {
        renderBackground(g);
        Ui.glow(g, px, py, px + pw, py + ph, 8, 0xA855F7);
        Ui.rrBorder(g, px, py, px + pw, py + ph, 8, 0xFF8B6BE0, 0xFF181820);
        Ui.item(g, Ui.iconFor("Znajomi"), px + 14, py + 12, 0.9f);
        g.drawText(textRenderer, "Znajomi", px + 34, py + 15, 0xFFFFFFFF, true);
        Ui.btn(g, textRenderer, px + pw - 14 - 56, py + 39, 56, 20, "Dodaj", mx, my);
        g.drawText(textRenderer, "Aura i domek ich pomijaja (kliknij nick, aby usunac):", px + 14, py + 68, 0xFF8F88A0, false);
        int y = py + 84;
        for (int i = 0; i < Math.min(10, Friends.list.size()); i++) {
            g.drawText(textRenderer, Friends.list.get(i), px + 20, y, 0xFF7CE38B, false);
            y += 13;
        }
        Ui.btn(g, textRenderer, px + pw / 2 - 35, py + ph - 28, 70, 20, "Wroc", mx, my);
        super.render(g, mx, my, d);
    }

    @Override
    public boolean mouseClicked(double dx, double dy, int b) {
        int mx = (int) dx, my = (int) dy;
        if (Ui.over(mx, my, px + pw - 14 - 56, py + 39, 56, 20)) { add(); return true; }
        int y = py + 84;
        for (int i = 0; i < Math.min(10, Friends.list.size()); i++) {
            if (Ui.over(mx, my, px + 16, y - 2, pw - 32, 13)) {
                Friends.list.remove(i);
                ConfigManager.save("default");
                return true;
            }
            y += 13;
        }
        if (Ui.over(mx, my, px + pw / 2 - 35, py + ph - 28, 70, 20)) { close(); return true; }
        return super.mouseClicked(dx, dy, b);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 257 && field.isFocused()) { add(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    @Override public void close() { client.setScreen(parent); }
}
