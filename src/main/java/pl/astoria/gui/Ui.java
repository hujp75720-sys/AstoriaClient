package pl.astoria.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class Ui {
    public static void rr(DrawContext g, int x1, int y1, int x2, int y2, int r, int c) {
        r = Math.max(0, Math.min(r, Math.min(x2 - x1, y2 - y1) / 2));
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * r - dy * dy));
            g.fill(x1 + inset, y1 + i, x2 - inset, y1 + i + 1, c);
            g.fill(x1 + inset, y2 - i - 1, x2 - inset, y2 - i, c);
        }
        g.fill(x1, y1 + r, x2, y2 - r, c);
    }

    public static void rrBorder(DrawContext g, int x1, int y1, int x2, int y2, int r, int border, int fill) {
        rr(g, x1, y1, x2, y2, r, border);
        rr(g, x1 + 1, y1 + 1, x2 - 1, y2 - 1, Math.max(0, r - 1), fill);
    }

    public static void glow(DrawContext g, int x1, int y1, int x2, int y2, int r, int rgb) {
        for (int i = 5; i >= 1; i--) {
            int a = 34 / i;
            rr(g, x1 - i, y1 - i, x2 + i, y2 + i, r + i, (a << 24) | rgb);
        }
    }

    public static void item(DrawContext g, Item item, int x, int y, float scale) {
        g.getMatrices().push();
        g.getMatrices().translate(x, y, 0);
        g.getMatrices().scale(scale, scale, 1f);
        g.drawItem(new ItemStack(item), 0, 0);
        g.getMatrices().pop();
    }

    public static Item iconFor(String n) {
        return switch (n) {
            case "Combat", "Aura" -> Items.DIAMOND_SWORD;
            case "Render" -> Items.ENDER_EYE;
            case "Utility" -> Items.TRIPWIRE_HOOK;
            case "Configi" -> Items.COMPARATOR;
            case "Interfejs" -> Items.ITEM_FRAME;
            case "Tracers" -> Items.SPYGLASS;
            case "Hitboxy" -> Items.SHIELD;
            case "AutoDomek" -> Items.BRICKS;
            case "X-Ray" -> Items.DIAMOND_ORE;
            case "NameTags" -> Items.NAME_TAG;
            case "AutoDrip" -> Items.POINTED_DRIPSTONE;
            case "Znajomi" -> Items.PLAYER_HEAD;
            case "Freecam" -> Items.ELYTRA;
            case "FOV" -> Items.COMPASS;
            case "ElytraTarget" -> Items.FIREWORK_ROCKET;
            default -> Items.PAPER;
        };
    }

    public static boolean over(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public static void btn(DrawContext g, net.minecraft.client.font.TextRenderer tr, int x, int y, int w, int h, String t, int mx, int my) {
        boolean o = over(mx, my, x, y, w, h);
        rrBorder(g, x, y, x + w, y + h, 4, o ? 0xFFA855F7 : 0xFF6D4FC2, o ? 0xFF2B2640 : 0xFF1D1B28);
        g.drawText(tr, t, x + (w - tr.getWidth(t)) / 2, y + (h - 8) / 2, 0xFFFFFFFF, false);
    }
}
