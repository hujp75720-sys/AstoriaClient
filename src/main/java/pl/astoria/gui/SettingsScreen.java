package pl.astoria.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import pl.astoria.module.Module;
import pl.astoria.module.XRay;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class SettingsScreen extends Screen {
    private static final Set<String> BOOL = Set.of("Gracze", "Moby", "Pokaz dystans", "Od dolu", "Tylko widoczni", "Fajerwerki", "Woda", "Lawa");
    private final Screen parent;
    private final Module m;
    private TextFieldWidget field;
    private String status = "";
    private String dragKey = null;
    private int px, py, pw = 300, ph;

    public SettingsScreen(Screen parent, Module m) { super(Text.literal(m.name)); this.parent = parent; this.m = m; }

    private List<String> keys() { return new ArrayList<>(m.nums.keySet()); }
    private int rowsEnd() { return py + 40 + keys().size() * 26; }

    @Override
    protected void init() {
        ph = 40 + keys().size() * 26 + 40 + (m.usesBlocks ? 36 + 8 * 13 + 8 : 0);
        px = (width - pw) / 2; py = (height - ph) / 2;
        if (m.usesBlocks) {
            field = new TextFieldWidget(textRenderer, px + 14, rowsEnd() + 4, pw - 28 - 64, 18, Text.literal("blok"));
            field.setMaxLength(64);
            field.setPlaceholder(Text.literal("np. white_wool"));
            addDrawableChild(field);
        }
    }

    private double step(String k) {
        if (m.num(k) >= 50) return 16;
        if (k.equals("Bloki na tick") || k.equals("Opoznienie") || m.name.equals("AutoDomek") || m.name.equals("X-Ray")) return 1;
        return 0.1;
    }

    private void adjust(String k, double d) {
        m.nums.put(k, Math.max(0, Math.round((m.num(k) + d) * 100) / 100.0));
        if (m instanceof XRay) XRay.reload();
    }


    private List<String> suggestions() {
        List<String> out = new ArrayList<>();
        if (field == null) return out;
        String t = field.getText().trim().toLowerCase().replace("minecraft:", "");
        if (t.isEmpty()) return out;
        List<String> starts = new ArrayList<>(), contains = new ArrayList<>();
        for (Identifier id : Registries.BLOCK.getIds()) {
            String path = id.getPath();
            if (path.startsWith(t)) starts.add(id.toString());
            else if (path.contains(t)) contains.add(id.toString());
        }
        java.util.Collections.sort(starts);
        java.util.Collections.sort(contains);
        out.addAll(starts);
        out.addAll(contains);
        return out.size() > 8 ? new ArrayList<>(out.subList(0, 8)) : out;
    }

    private void addId(String id) {
        if (!m.blocks.contains(id)) m.blocks.add(id);
        status = "";
        if (m instanceof XRay) XRay.reload();
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 257 && field != null && field.isFocused()) {
            List<String> s = suggestions();
            if (!s.isEmpty()) { addId(s.get(0)); field.setText(""); } else addBlock();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }


    private void setSlider(String k, double mx) {
        double[] rg = m.ranges.get(k);
        int tx1 = px + pw - 190, tx2 = px + pw - 60;
        double t = Math.max(0, Math.min(1, (mx - tx1) / (tx2 - tx1)));
        m.nums.put(k, (double) Math.round(rg[0] + t * (rg[1] - rg[0])));
    }

    @Override
    public boolean mouseDragged(double mx, double my, int b, double dx, double dy) {
        if (dragKey != null) { setSlider(dragKey, mx); return true; }
        return super.mouseDragged(mx, my, b, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int b) {
        dragKey = null;
        return super.mouseReleased(mx, my, b);
    }

    private void addBlock() {
        String s = field.getText().trim().toLowerCase();
        if (s.isEmpty()) return;
        if (!s.contains(":")) s = "minecraft:" + s;
        if (!Registries.ITEM.containsId(new Identifier(s))) { status = "Nie ma takiego bloku"; return; }
        if (!m.blocks.contains(s)) m.blocks.add(s);
        field.setText("");
        status = "";
        if (m instanceof XRay) XRay.reload();
    }

    @Override
    public void render(DrawContext g, int mx, int my, float d) {
        renderBackground(g);
        Ui.glow(g, px, py, px + pw, py + ph, 8, 0xA855F7);
        Ui.rrBorder(g, px, py, px + pw, py + ph, 8, 0xFF8B6BE0, 0xFF181820);
        Icons.draw(g, m.name, px + 14, py + 12, 0xFFC4B5FD);
        g.drawText(textRenderer, m.name, px + 34, py + 15, 0xFFFFFFFF, true);
        int y = py + 40;
        for (String k : keys()) {
            g.drawText(textRenderer, k, px + 16, y + 6, 0xFFB0A9C0, false);
            if (m.ranges.containsKey(k)) {
                double[] rg = m.ranges.get(k);
                int tx1 = px + pw - 190, tx2 = px + pw - 60;
                double t = (m.num(k) - rg[0]) / (rg[1] - rg[0]);
                int fx = (int) (tx1 + (tx2 - tx1) * Math.max(0, Math.min(1, t)));
                Ui.rr(g, tx1, y + 8, tx2, y + 12, 2, 0xFF2A2636);
                Ui.rr(g, tx1, y + 8, Math.max(tx1 + 2, fx), y + 12, 2, 0xFFA855F7);
                Ui.rrBorder(g, fx - 4, y + 4, fx + 4, y + 16, 3, 0xFFC4B5FD, 0xFF1D1B28);
                g.drawText(textRenderer, String.valueOf((int) m.num(k)), px + pw - 50, y + 6, 0xFFFFFFFF, false);
            } else if (BOOL.contains(k)) {
                Ui.btn(g, textRenderer, px + pw - 70, y, 56, 20, m.num(k) > 0 ? "ON" : "OFF", mx, my);
            } else {
                Ui.btn(g, textRenderer, px + pw - 110, y, 20, 20, "-", mx, my);
                String v = String.valueOf(m.num(k));
                if (v.endsWith(".0")) v = v.substring(0, v.length() - 2);
                g.drawText(textRenderer, v, px + pw - 80 + (30 - textRenderer.getWidth(v)) / 2, y + 6, 0xFFFFFFFF, false);
                Ui.btn(g, textRenderer, px + pw - 34, y, 20, 20, "+", mx, my);
            }
            y += 26;
        }
        if (m.usesBlocks) {
            Ui.btn(g, textRenderer, px + pw - 14 - 56, rowsEnd() + 3, 56, 20, "Dodaj", mx, my);
            List<String> sug = suggestions();
            boolean typing = !sug.isEmpty();
            List<String> show = typing ? sug : m.blocks;
            String head = typing ? "Podpowiedzi (kliknij, aby dodac):" : (status.isEmpty() ? "Bloki (kliknij, aby usunac):" : status);
            g.drawText(textRenderer, head, px + 16, rowsEnd() + 30, 0xFF8F88A0, false);
            int by = rowsEnd() + 44;
            for (int i = 0; i < Math.min(8, show.size()); i++) {
                g.drawText(textRenderer, show.get(i).replace("minecraft:", ""), px + 20, by, typing ? 0xFF7DB4FF : 0xFFC4B5FD, false);
                by += 13;
            }
            if (!typing && m.blocks.size() > 8) g.drawText(textRenderer, "... +" + (m.blocks.size() - 8), px + 20, by, 0xFF8F88A0, false);
        }
        Ui.btn(g, textRenderer, px + pw / 2 - 35, py + ph - 28, 70, 20, "Wroc", mx, my);
        super.render(g, mx, my, d);
    }

    @Override
    public boolean mouseClicked(double dx, double dy, int b) {
        int mx = (int) dx, my = (int) dy;
        int y = py + 40;
        for (String k : keys()) {
            if (m.ranges.containsKey(k)) {
                if (Ui.over(mx, my, px + pw - 194, y, 138, 20)) { dragKey = k; setSlider(k, mx); return true; }
            } else if (BOOL.contains(k)) {
                if (Ui.over(mx, my, px + pw - 70, y, 56, 20)) { m.nums.put(k, m.num(k) > 0 ? 0.0 : 1.0); if (m instanceof XRay) XRay.reload(); return true; }
            } else {
                if (Ui.over(mx, my, px + pw - 110, y, 20, 20)) { adjust(k, -step(k)); return true; }
                if (Ui.over(mx, my, px + pw - 34, y, 20, 20)) { adjust(k, step(k)); return true; }
            }
            y += 26;
        }
        if (m.usesBlocks) {
            if (Ui.over(mx, my, px + pw - 14 - 56, rowsEnd() + 3, 56, 20)) { addBlock(); return true; }
            List<String> sug = suggestions();
            boolean typing = !sug.isEmpty();
            List<String> show = typing ? sug : m.blocks;
            int by = rowsEnd() + 44;
            for (int i = 0; i < Math.min(8, show.size()); i++) {
                if (Ui.over(mx, my, px + 16, by - 2, pw - 32, 13)) {
                    if (typing) { addId(show.get(i)); field.setText(""); }
                    else { m.blocks.remove(i); if (m instanceof XRay) XRay.reload(); }
                    return true;
                }
                by += 13;
            }
        }
        if (Ui.over(mx, my, px + pw / 2 - 35, py + ph - 28, 70, 20)) { close(); return true; }
        return super.mouseClicked(dx, dy, b);
    }

    @Override public void close() { client.setScreen(parent); }
}
