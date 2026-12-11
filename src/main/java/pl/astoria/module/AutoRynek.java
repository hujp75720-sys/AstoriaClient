package pl.astoria.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pl.astoria.gui.AutoRynekScreen;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AutoRynek extends Module {

    public enum State {
        SCANNING,
        WAITING_CONFIRM,
        TURNING_PAGE
    }

    // === Dane snajpa ===
    public static String targetItemName = "";
    public static Item targetItem = null;          // ← NOWE: dokładny item
    public static String requiredLoreFragment = ""; // opcjonalnie (np. "Serce" w lore)
    public static double maxPrice = 0.0;
    public static boolean activeSnipe = false;

    private State state = State.SCANNING;
    private int cooldown = 0;
    private int pageTurns = 0;
    private int maxPageTurns = 15;

    private static final Pattern EXACT_PAREN_PATTERN = Pattern.compile("\\(\\$([0-9.,]+)\\)");
    private static final Pattern SHORT_PRICE_PATTERN = Pattern.compile("\\$([0-9.,]+)\\s*(k|tys|mln|m|mld|b)?", Pattern.CASE_INSENSITIVE);

    public AutoRynek() {
        super("AutoRynek", "Szuka dobrej ceny po stronach, klika potwierdzenie i nie cofa GUI", "Misc");
        nums.put("OpoznienieTick", 3.0);
        nums.put("MaxStron", 15.0);
    }

    /**
     * Wywoływane przy środkowym przycisku myszy na slocie.
     */
    public static void handleMiddleClick(MinecraftClient mc, Slot slot) {
        if (mc == null || mc.player == null) return;
        if (slot == null || !slot.hasStack()) return;

        // Nie bierzemy itemów z ekwipunku gracza
        if (slot.inventory == mc.player.getInventory()) return;

        ItemStack stack = slot.getStack();
        String cleanName = Formatting.strip(stack.getName().getString());
        if (cleanName == null || cleanName.isEmpty()) return;

        targetItemName = cleanName.trim();
        targetItem = stack.getItem();                 // ← zapamiętujemy dokładny item
        requiredLoreFragment = "";                    // na razie puste, możesz dodać później
        maxPrice = 0.0;
        activeSnipe = false;

        mc.setScreen(new AutoRynekScreen(mc.currentScreen, targetItemName));
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;

        if (!activeSnipe || targetItemName.isEmpty() || maxPrice <= 0 || targetItem == null) {
            state = State.SCANNING;
            pageTurns = 0;
            return;
        }

        if (!(mc.currentScreen instanceof HandledScreen<?> screen)) {
            state = State.SCANNING;
            return;
        }

        if (cooldown > 0) {
            cooldown--;
            return;
        }

        int baseDelay = Math.max(2, (int) num("OpoznienieTick"));
        maxPageTurns = Math.max(1, (int) num("MaxStron"));

        String title = Formatting.strip(screen.getTitle().getString());
        String lowerTitle = title != null ? title.toLowerCase() : "";
        int syncId = screen.getScreenHandler().syncId;

        // === EKRAN POTWIERDZENIA ===
        if (lowerTitle.contains("zakup") || lowerTitle.contains("potwierdz") || lowerTitle.contains("confirm")
                || lowerTitle.contains("czy na pewno") || lowerTitle.contains("potwierdzenie")) {
            Slot confirmSlot = findConfirmSlot(screen);
            if (confirmSlot != null) {
                mc.interactionManager.clickSlot(syncId, confirmSlot.id, 0, SlotActionType.PICKUP, mc.player);
                cooldown = baseDelay + 3;
                state = State.SCANNING;
                // nie wyłączamy activeSnipe – może być więcej ofert
            }
            return;
        }

        // === SZUKANIE NAJLEPSZEJ OFERTY ===
        Slot bestDeal = null;
        double bestPrice = Double.MAX_VALUE;

        for (Slot slot : screen.getScreenHandler().slots) {
            if (slot.inventory == mc.player.getInventory()) continue;
            if (!slot.hasStack()) continue;

            ItemStack stack = slot.getStack();

            // 1. Musi być dokładnie ten sam Item
            if (stack.getItem() != targetItem) continue;

            // 2. Nazwa musi się zgadzać
            String cleanStackName = Formatting.strip(stack.getName().getString());
            if (cleanStackName == null) continue;
            if (!cleanStackName.trim().equalsIgnoreCase(targetItemName)) continue;

            // 3. Opcjonalnie: fragment lore
            if (!requiredLoreFragment.isEmpty()) {
                boolean loreOk = false;
                for (Text line : stack.getTooltip(mc.player, TooltipContext.BASIC)) {
                    String raw = Formatting.strip(line.getString());
                    if (raw != null && raw.toLowerCase().contains(requiredLoreFragment.toLowerCase())) {
                        loreOk = true;
                        break;
                    }
                }
                if (!loreOk) continue;
            }

            double price = extractPrice(mc, stack);
            if (price > 0 && price <= maxPrice && price < bestPrice) {
                bestPrice = price;
                bestDeal = slot;
            }
        }

        if (bestDeal != null) {
            mc.interactionManager.clickSlot(syncId, bestDeal.id, 0, SlotActionType.PICKUP, mc.player);
            cooldown = baseDelay + 3;
            state = State.WAITING_CONFIRM;
            pageTurns = 0;
            return;
        }

        // === PRZECHODZENIE NA NASTĘPNĄ STRONĘ ===
        Slot nextPageSlot = findNavSlot(screen,
                "następna", "nastepna", "next", "dalej", ">>", "→", "›");
        if (nextPageSlot != null && pageTurns < maxPageTurns) {
            mc.interactionManager.clickSlot(syncId, nextPageSlot.id, 0, SlotActionType.PICKUP, mc.player);
            pageTurns++;
            cooldown = baseDelay + 2;
            state = State.TURNING_PAGE;
            return;
        }

        // === WRACANIE NA PIERWSZĄ STRONĘ (gdy skończyły się strony) ===
        if (pageTurns >= maxPageTurns) {
            Slot firstPageSlot = findNavSlot(screen,
                    "pierwsza", "first", "początek", "poczatek", "<<", "←");
            if (firstPageSlot != null) {
                mc.interactionManager.clickSlot(syncId, firstPageSlot.id, 0, SlotActionType.PICKUP, mc.player);
                pageTurns = 0;
                cooldown = baseDelay + 4;
            } else {
                // fallback – klikaj poprzednią aż do początku
                Slot prev = findNavSlot(screen, "poprzednia", "previous", "prev", "wstecz", "<<");
                if (prev != null) {
                    mc.interactionManager.clickSlot(syncId, prev.id, 0, SlotActionType.PICKUP, mc.player);
                    pageTurns = Math.max(0, pageTurns - 1);
                    cooldown = baseDelay + 2;
                }
            }
        }
    }

    private Slot findConfirmSlot(HandledScreen<?> screen) {
        for (Slot slot : screen.getScreenHandler().slots) {
            if (slot.inventory == MinecraftClient.getInstance().player.getInventory() || !slot.hasStack()) continue;

            String name = Formatting.strip(slot.getStack().getName().getString());
            if (name == null) continue;

            String lower = name.toLowerCase();
            if (lower.contains("potwierdz") || lower.contains("kup") || lower.contains("tak")
                    || lower.contains("akceptuj") || lower.contains("confirm") || lower.contains("yes")
                    || lower.contains("zatwierdź") || lower.contains("zatwierdz")) {
                return slot;
            }
        }
        return null;
    }

    private Slot findNavSlot(HandledScreen<?> screen, String... keywords) {
        for (Slot slot : screen.getScreenHandler().slots) {
            if (slot.inventory == MinecraftClient.getInstance().player.getInventory() || !slot.hasStack()) continue;

            String name = Formatting.strip(slot.getStack().getName().getString());
            if (name == null) continue;

            String lower = name.toLowerCase();
            for (String kw : keywords) {
                if (lower.contains(kw.toLowerCase())) {
                    return slot;
                }
            }
        }
        return null;
    }

    public static double extractPrice(MinecraftClient mc, ItemStack stack) {
        List<Text> lore = stack.getTooltip(mc.player, TooltipContext.BASIC);
        for (Text line : lore) {
            String raw = Formatting.strip(line.getString());
            if (raw == null) continue;

            String lower = raw.toLowerCase();
            if (!lower.contains("cena") && !lower.contains("koszt") && !lower.contains("$") && !lower.contains("price")) continue;

            Matcher parenMatcher = EXACT_PAREN_PATTERN.matcher(raw);
            if (parenMatcher.find()) {
                return parseNumber(parenMatcher.group(1), "");
            }

            Matcher shortMatcher = SHORT_PRICE_PATTERN.matcher(raw);
            if (shortMatcher.find()) {
                String numPart = shortMatcher.group(1);
                String suffix = shortMatcher.group(2) != null ? shortMatcher.group(2) : "";
                return parseNumber(numPart, suffix);
            }
        }
        return -1;
    }

    public static double parseUserInput(String input) {
        if (input == null) return -1;
        String cleaned = input.trim().replace("$", "").replace(" ", "");
        Matcher m = Pattern.compile("^([0-9.,]+)\\s*(k|tys|mln|m|mld|b)?$", Pattern.CASE_INSENSITIVE).matcher(cleaned);
        if (!m.matches()) return -1;
        return parseNumber(m.group(1), m.group(2) != null ? m.group(2) : "");
    }

    private static double parseNumber(String numStr, String suffix) {
        try {
            if (numStr.chars().filter(ch -> ch == ',').count() > 1) {
                numStr = numStr.replace(",", "");
            } else if (numStr.contains(",") && !suffix.isEmpty()) {
                numStr = numStr.replace(",", ".");
            } else if (numStr.contains(",") && numStr.substring(numStr.indexOf(',') + 1).length() == 3) {
                numStr = numStr.replace(",", "");
            } else {
                numStr = numStr.replace(",", ".");
            }

            double val = Double.parseDouble(numStr);
            return switch (suffix.toLowerCase()) {
                case "k", "tys" -> val * 1_000.0;
                case "m", "mln" -> val * 1_000_000.0;
                case "b", "mld" -> val * 1_000_000_000.0;
                default -> val;
            };
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}