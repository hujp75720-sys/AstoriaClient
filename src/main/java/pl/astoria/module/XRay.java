package pl.astoria.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.block.Block;
import net.minecraft.registry.Registries;

public class XRay extends Module {
    public XRay() {
        super("X-Ray", "Pokazuje tylko wybrane bloki (PPM = wybor)");
        usesBlocks = true;
        for (String s : new String[]{"diamond_ore", "deepslate_diamond_ore", "iron_ore", "gold_ore",
                "emerald_ore", "ancient_debris", "redstone_ore", "lapis_ore", "coal_ore"})
            blocks.add("minecraft:" + s);
    }

    public boolean visible(Block b) { return blocks.contains(Registries.BLOCK.getId(b).toString()); }

    @Override public void onEnable() { reload(); }
    @Override public void onDisable() { reload(); }
    public static void reload() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.worldRenderer != null) mc.worldRenderer.reload();
    }
}
