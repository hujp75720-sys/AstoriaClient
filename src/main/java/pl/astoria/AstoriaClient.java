package pl.astoria;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import pl.astoria.gui.ClickGui;
import pl.astoria.gui.HudEditor;
import pl.astoria.module.Module;
import pl.astoria.module.ModuleManager;

public class AstoriaClient implements ClientModInitializer {
    public static final String NAME = "AstoriaClient";
    public static ModuleManager modules;
    public static KeyBinding openGui;
    public static long lastOpen = 0;
    private static boolean loaded = false;

    @Override
    public void onInitializeClient() {
        modules = new ModuleManager();
        openGui = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.astoria.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, NAME));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!loaded) { loaded = true; ConfigManager.load("default"); }
            while (openGui.wasPressed()) {
                if (mc.currentScreen == null) {
                    if (System.currentTimeMillis() - lastOpen < 400) mc.setScreen(new HudEditor());
                    else mc.setScreen(new ClickGui());
                    lastOpen = System.currentTimeMillis();
                }
            }
            if (mc.player == null || mc.world == null) return;
            long h = mc.getWindow().getHandle();
            for (Module m : modules.all) {
                if (m.key >= 0) {
                    boolean down = InputUtil.isKeyPressed(h, m.key);
                    if (down && !m.wasDown && mc.currentScreen == null) m.toggle();
                    m.wasDown = down;
                }
                if (m.enabled) m.onTick(mc);
            }
        });
        WorldRenderEvents.LAST.register(ctx -> {
            for (Module m : modules.all) if (m.enabled) m.onRender(ctx);
        });
        HudRenderCallback.EVENT.register((g, td) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.options.hudHidden) return;
            for (Module m : modules.all) if (m.enabled) m.onHud(g, td);
            if (mc.currentScreen == null || mc.currentScreen instanceof ChatScreen) Hud.render(g, false);
        });
    }
}
