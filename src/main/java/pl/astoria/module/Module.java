package pl.astoria.module;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.*;

public abstract class Module {
    public final String name, description, category;
    public boolean enabled;
    public int key = -1;
    public boolean wasDown = false;
    public final Map<String, Double> nums = new LinkedHashMap<>();
    public final List<String> blocks = new ArrayList<>();
    public final Map<String, double[]> ranges = new HashMap<>();
    public boolean usesBlocks = false;

    protected Module(String name, String description, String category) {
        this.name = name; this.description = description; this.category = category;
    }

    public void toggle() {
        enabled = !enabled;
        if (enabled) onEnable(); else onDisable();
    }
    public double num(String k) { return nums.getOrDefault(k, 0.0); }

    public void onEnable() {}
    public void onDisable() {}
    public void onTick(MinecraftClient mc) {}
    public void onRender(WorldRenderContext ctx) {}
    public void onHud(DrawContext g, float tickDelta) {}
}
