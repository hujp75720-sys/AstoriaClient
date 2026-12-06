package pl.astoria.module;

import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.registry.Registries;

public class XRay extends Module {
    private double prevGamma = 1.0;
    public XRay() {
        super("X-Ray", "Pokazuje tylko wybrane bloki", "Render");
        usesBlocks = true;
        for (String s : new String[]{"diamond_ore", "deepslate_diamond_ore", "iron_ore", "gold_ore",
                "emerald_ore", "ancient_debris", "redstone_ore", "lapis_ore", "coal_ore"})
            blocks.add("minecraft:" + s);
    }

    public boolean visible(Block b) { return blocks.contains(Registries.BLOCK.getId(b).toString()); }

    @Override public void onEnable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options != null) { prevGamma = mc.options.getGamma().getValue(); mc.options.getGamma().setValue(16.0); }
        reload();
    }
    @Override public void onDisable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options != null) mc.options.getGamma().setValue(Math.min(prevGamma, 1.0));
        reload();
    }
    public static void reload() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.worldRenderer != null) mc.worldRenderer.reload();
    }
}
