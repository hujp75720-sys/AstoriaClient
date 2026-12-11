package pl.astoria.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import pl.astoria.module.Module;
import pl.astoria.module.ModuleManager; // dostosuj do swojej klasy

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AstoriaClickGui extends Screen {

    private final List<CategoryButton> categories = new ArrayList<>();
    private CategoryButton selectedCategory;
    private final List<ModuleButton> moduleButtons = new ArrayList<>();
    private String search = "";
    private int scroll;

    // Kolory dokładnie w stylu screena
    private static final int BG_DARK       = 0xFF0F0F14;
    private static final int BG_PANEL      = 0xFF16161D;
    private static final int BG_SIDEBAR    = 0xFF121218;
    private static final int ACCENT        = 0xFFB44AFF; // fiolet
    private static final int ACCENT_HOVER  = 0xFFC96BFF;
    private static final int TEXT_WHITE    = 0xFFFFFFFF;
    private static final int TEXT_GRAY     = 0xFFAAAAAA;
    private static final int TOGGLE_OFF    = 0xFF2A2A35;
    private static final int TOGGLE_ON     = 0xFFB44AFF;

    public AstoriaClickGui() {
        super(Text.literal("Astoria"));
        
        // Kategorie (dostosuj nazwy do swoich)
        categories.add(new CategoryButton("Combat", "⚔"));
        categories.add(new CategoryButton("Render", "👁"));
        categories.add(new CategoryButton("Utility", "🔧"));
        categories.add(new CategoryButton("Configi", "⚙"));
        categories.add(new CategoryButton("Interfejs", "🖥"));
        categories.add(new CategoryButton("Znajomi", "👥"));

        selectedCategory = categories.get(0);
        rebuildModules();
    }

    private void rebuildModules() {
        moduleButtons.clear();
        // Tutaj pobierasz moduły z Managera
        // Przykład:
        /*
        for (Module m : ModuleManager.getModules()) {
            if (m.getCategory().equalsIgnoreCase(selectedCategory.name)) {
                if (search.isEmpty() || m.getName().toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))) {
                    moduleButtons.add(new ModuleButton(m));
                }
            }
        }
        */
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // Tło
        context.fill(0, 0, width, height, 0xCC000000);

        int panelW = 520;
        int panelH = 340;
        int x = (width - panelW) / 2;
        int y = (height - panelH) / 2;

        // Główny panel
        fillRounded(context, x, y, x + panelW, y + panelH, 12, BG_PANEL);

        // Sidebar
        fillRounded(context, x, y, x + 140, y + panelH, 12, BG_SIDEBAR);
        // przycięcie prawego rogu sidebara
        context.fill(x + 120, y, x + 140, y + panelH, BG_SIDEBAR);

        // Logo
        context.drawText(textRenderer, "A", x + 18, y + 18, ACCENT, false);
        context.drawText(textRenderer, "Astoria", x + 36, y + 18, TEXT_WHITE, false);
        context.drawText(textRenderer, "1.20.1", x + 36, y + 30, TEXT_GRAY, false);

        // Kategorie
        int catY = y + 60;
        for (CategoryButton cat : categories) {
            boolean selected = cat == selectedCategory;
            boolean hovered = mouseX >= x + 10 && mouseX <= x + 130 && mouseY >= catY && mouseY <= catY + 28;

            if (selected) {
                fillRounded(context, x + 8, catY, x + 132, catY + 28, 8, ACCENT);
            } else if (hovered) {
                fillRounded(context, x + 8, catY, x + 132, catY + 28, 8, 0x33FFFFFF);
            }

            int color = selected ? 0xFF1A1A22 : TEXT_WHITE;
            context.drawText(textRenderer, cat.icon + "  " + cat.name, x + 18, catY + 9, color, false);
            catY += 34;
        }

        // Prawa strona - nagłówek
        context.drawText(textRenderer, "Astoria  >  " + selectedCategory.name, x + 160, y + 18, TEXT_GRAY, false);

        // Search bar
        fillRounded(context, x + 160, y + 38, x + panelW - 20, y + 58, 6, 0xFF1E1E28);
        context.drawText(textRenderer, search.isEmpty() ? "Szukaj..." : search, x + 170, y + 44, search.isEmpty() ? TEXT_GRAY : TEXT_WHITE, false);

        // Lista modułów
        int modY = y + 75;
        for (ModuleButton btn : moduleButtons) {
            if (modY > y + panelH - 40) break;

            boolean hovered = mouseX >= x + 155 && mouseX <= x + panelW - 20 && mouseY >= modY && mouseY <= modY + 32;

            fillRounded(context, x + 155, modY, x + panelW - 20, modY + 32, 8, hovered ? 0xFF1E1E28 : 0xFF191922);

            // Nazwa
            context.drawText(textRenderer, btn.module.getName(), x + 170, modY + 11, TEXT_WHITE, false);

            // Toggle
            int toggleX = x + panelW - 70;
            int toggleY = modY + 8;
            boolean enabled = btn.module.isEnabled();

            fillRounded(context, toggleX, toggleY, toggleX + 40, toggleY + 16, 8, enabled ? TOGGLE_ON : TOGGLE_OFF);
            // kółko
            int circleX = enabled ? toggleX + 24 : toggleX + 4;
            context.fill(circleX, toggleY + 3, circleX + 10, toggleY + 13, 0xFFFFFFFF);

            // BRAK / opis
            context.drawText(textRenderer, "BRAK", x + panelW - 110, modY + 11, TEXT_GRAY, false);

            modY += 38;
        }

        // Dolny pasek
        fillRounded(context, x, y + panelH - 36, x + panelW, y + panelH, 12, 0xFF0D0D12);
        context.fill(x, y + panelH - 36, x + panelW, y + panelH - 24, 0xFF0D0D12); // prostokąt

        context.drawText(textRenderer, "anoikk", x + 20, y + panelH - 24, TEXT_WHITE, false);
        context.drawText(textRenderer, "Astoria Client", x + 20, y + panelH - 14, TEXT_GRAY, false);
        context.drawText(textRenderer, moduleButtons.size() + " modułów  •  0 aktywne", x + panelW - 160, y + panelH - 20, TEXT_GRAY, false);

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int panelW = 520;
        int panelH = 340;
        int x = (width - panelW) / 2;
        int y = (height - panelH) / 2;

        // Kategorie
        int catY = y + 60;
        for (CategoryButton cat : categories) {
            if (mouseX >= x + 10 && mouseX <= x + 130 && mouseY >= catY && mouseY <= catY + 28) {
                selectedCategory = cat;
                rebuildModules();
                return true;
            }
            catY += 34;
        }

        // Toggle modułów
        int modY = y + 75;
        for (ModuleButton btn : moduleButtons) {
            if (mouseX >= x + 155 && mouseX <= x + panelW - 20 && mouseY >= modY && mouseY <= modY + 32) {
                btn.module.toggle();
                return true;
            }
            modY += 38;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) { // ESC
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    // Proste zaokrąglone prostokąty (na 1.20.1 / 1.21)
    private void fillRounded(DrawContext ctx, int x1, int y1, int x2, int y2, int radius, int color) {
        ctx.fill(x1 + radius, y1, x2 - radius, y2, color);
        ctx.fill(x1, y1 + radius, x2, y2 - radius, color);
        // rogi (proste)
        ctx.fill(x1, y1, x1 + radius, y1 + radius, color);
        ctx.fill(x2 - radius, y1, x2, y1 + radius, color);
        ctx.fill(x1, y2 - radius, x1 + radius, y2, color);
        ctx.fill(x2 - radius, y2 - radius, x2, y2, color);
    }

    private static class CategoryButton {
        String name, icon;
        CategoryButton(String name, String icon) {
            this.name = name;
            this.icon = icon;
        }
    }

    private static class ModuleButton {
        Module module;
        ModuleButton(Module m) {
            this.module = m;
        }
    }
}