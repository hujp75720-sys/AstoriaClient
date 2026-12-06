package pl.astoria;

import com.google.gson.*;
import net.minecraft.client.MinecraftClient;
import pl.astoria.module.Module;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Base64;

public class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static Path dir() {
        Path p = MinecraftClient.getInstance().runDirectory.toPath().resolve("astoria").resolve("configs");
        try { Files.createDirectories(p); } catch (Exception ignored) {}
        return p;
    }

    public static JsonObject toJson() {
        JsonObject root = new JsonObject();
        for (Module m : AstoriaClient.modules.all) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.enabled);
            JsonObject nums = new JsonObject();
            m.nums.forEach(nums::addProperty);
            o.add("nums", nums);
            JsonArray blocks = new JsonArray();
            m.blocks.forEach(blocks::add);
            o.add("blocks", blocks);
            root.add(m.name, o);
        }
        return root;
    }

    public static void fromJson(JsonObject root) {
        for (Module m : AstoriaClient.modules.all) {
            if (!root.has(m.name)) continue;
            JsonObject o = root.getAsJsonObject(m.name);
            boolean en = o.has("enabled") && o.get("enabled").getAsBoolean();
            if (en != m.enabled) m.toggle();
            if (o.has("nums")) o.getAsJsonObject("nums").entrySet()
                    .forEach(e -> m.nums.put(e.getKey(), e.getValue().getAsDouble()));
            if (o.has("blocks")) {
                m.blocks.clear();
                o.getAsJsonArray("blocks").forEach(b -> m.blocks.add(b.getAsString()));
            }
        }
    }

    public static boolean save(String name) {
        try {
            Files.writeString(dir().resolve(name + ".json"), GSON.toJson(toJson()));
            return true;
        } catch (Exception e) { return false; }
    }

    public static boolean load(String name) {
        try {
            Path f = dir().resolve(name + ".json");
            if (!Files.exists(f)) return false;
            fromJson(JsonParser.parseString(Files.readString(f)).getAsJsonObject());
            return true;
        } catch (Exception e) { return false; }
    }

    /** Kod do wysłania komuś (schowek). */
    public static String export() {
        return Base64.getEncoder().encodeToString(GSON.toJson(toJson()).getBytes(StandardCharsets.UTF_8));
    }

    public static boolean importCode(String code) {
        try {
            String json = new String(Base64.getDecoder().decode(code.trim()), StandardCharsets.UTF_8);
            fromJson(JsonParser.parseString(json).getAsJsonObject());
            return true;
        } catch (Exception e) { return false; }
    }
}
