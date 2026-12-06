package pl.astoria;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import pl.astoria.gui.ClickGui;
import pl.astoria.module.Module;
import pl.astoria.module.ModuleManager;

public class AstoriaClient implements ClientModInitializer {
    public static final String NAME = "AstoriaClient";
    public static ModuleManager modules;
    private static KeyBinding openGui;

    @Override
    public void onInitializeClient() {
        modules = new ModuleManager();
        ConfigManager.load("default");
        openGui = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.astoria.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, NAME));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openGui.wasPressed()) {
                if (mc.currentScreen == null) mc.setScreen(new ClickGui());
            }
            if (mc.player == null || mc.world == null) return;
            for (Module m : modules.all) if (m.enabled) m.onTick(mc);
        });
        WorldRenderEvents.LAST.register(ctx -> {
            for (Module m : modules.all) if (m.enabled) m.onRender(ctx);
        });
    }
}
