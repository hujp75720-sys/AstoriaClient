package pl.astoria.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import pl.astoria.module.Module;
import pl.astoria.module.XRay;

import java.util.ArrayList;
import java.util.List;

/** Ustawienia modulu: suwaki liczbowe (+/-) oraz wybor blokow (wpisz nazwe, np. birch_planks). */
public class SettingsScreen extends Screen {
    private final Screen parent;
    private final Module m;
    private TextFieldWidget field;
    private String status = "";

    public SettingsScreen(Screen parent, Module m) { super(Text.literal(m.name)); this.parent = parent; this.m = m; }

    @Override
    protected void init() {
        int cx = width / 2, y = 50;
        for (String k : new ArrayList<>(m.nums.keySet())) {
            final String key = k;
            double step = m.num(k) >= 10 ? 8 : 0.1;
            addDrawableChild(ButtonWidget.builder(Text.literal("-"), b -> adjust(key, -step)).dimensions(cx + 40, y, 20, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("+"), b -> adjust(key, step)).dimensions(cx + 64, y, 20, 20).build());
            y += 26;
        }
        if (m.usesBlocks) {
            field = new TextFieldWidget(textRenderer, cx - 120, y + 20, 160, 20, Text.literal("blok"));
            field.setMaxLength(64);
            field.setPlaceholder(Text.literal("np. white_wool"));
            addDrawableChild(field);
            addDrawableChild(ButtonWidget.builder(Text.literal("Dodaj"), b -> addBlock()).dimensions(cx + 44, y + 20, 40, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Wyczysc"), b -> { m.blocks.clear(); if (m instanceof XRay) XRay.reload(); }).dimensions(cx + 88, y + 20, 50, 20).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Wroc"), b -> client.setScreen(parent)).dimensions(cx - 40, height - 30, 80, 20).build());
    }

    private void adjust(String k, double d) {
        double v = Math.max(0, Math.round((m.num(k) + d) * 100) / 100.0);
        m.nums.put(k, v);
        if (m instanceof XRay) XRay.reload();
    }

    private void addBlock() {
        String s = field.getText().trim().toLowerCase();
        if (!s.contains(":")) s = "minecraft:" + s;
        Identifier id = new Identifier(s);
        if (!Registries.ITEM.containsId(id)) { status = "Nie ma takiego bloku: " + s; return; }
        if (!m.blocks.contains(s)) m.blocks.add(s);
        field.setText("");
        status = "Dodano: " + s;
        if (m instanceof XRay) XRay.reload();
    }

    @Override
    public void render(DrawContext g, int mx, int my, float d) {
        renderBackground(g);
        int cx = width / 2, y = 50;
        g.drawCenteredTextWithShadow(textRenderer, m.name, cx, 25, 0xFFA855F7);
        for (String k : m.nums.keySet()) {
            g.drawText(textRenderer, k + ": " + m.num(k), cx - 120, y + 6, 0xFFFFFFFF, false);
            y += 26;
        }
        if (m.usesBlocks) {
            g.drawText(textRenderer, "Bloki (" + m.blocks.size() + "):", cx - 120, y + 5, 0xFFFFFFFF, false);
            List<String> shown = m.blocks.subList(0, Math.min(m.blocks.size(), 8));
            int by = y + 48;
            for (String b : shown) { g.drawText(textRenderer, "- " + b.replace("minecraft:", ""), cx - 120, by, 0xFFC4B5FD, false); by += 11; }
            if (m.blocks.size() > 8) g.drawText(textRenderer, "... +" + (m.blocks.size() - 8), cx - 120, by, 0xFF8F88A0, false);
            g.drawText(textRenderer, status, cx - 120, height - 50, 0xFFFFD166, false);
        }
        super.render(g, mx, my, d);
    }
}
