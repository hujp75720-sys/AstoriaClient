package pl.astoria.gui;

import net.minecraft.client.gui.DrawContext;

public class Icons {
    public static void draw(DrawContext g, String name, int x, int y, int color) {
        Ui.item(g, Ui.iconFor(name), x, y, 0.75f);
    }
}
