package pl.astoria;

import com.google.gson.*;
import net.minecraft.client.MinecraftClient;
import pl.astoria.module.Module;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Base64;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Gson COMPACT = new Gson();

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
            o.addProperty("key", m.key);
            JsonObject nums = new JsonObject();
            m.nums.forEach(nums::addProperty);
            o.add("nums", nums);
            JsonArray blocks = new JsonArray();
            m.blocks.forEach(blocks::add);
            o.add("blocks", blocks);
            root.add(m.name, o);
        }
        JsonObject hud = new JsonObject();
        hud.addProperty("x", Hud.x);
        hud.addProperty("y", Hud.y);
        hud.addProperty("scale", Hud.scale);
        root.add("_hud", hud);
        JsonArray fr = new JsonArray();
        Friends.list.forEach(fr::add);
        root.add("_friends", fr);
        return root;
    }

    public static void fromJson(JsonObject root) {
        if (root.has("_friends")) {
            Friends.list.clear();
            root.getAsJsonArray("_friends").forEach(f -> Friends.list.add(f.getAsString()));
        }
        if (root.has("_hud")) {
            JsonObject h = root.getAsJsonObject("_hud");
            if (h.has("x")) Hud.x = h.get("x").getAsInt();
            if (h.has("y")) Hud.y = h.get("y").getAsInt();
            if (h.has("scale")) Hud.scale = h.get("scale").getAsFloat();
        }
        for (Module m : AstoriaClient.modules.all) {
            if (!root.has(m.name)) continue;
            JsonObject o = root.getAsJsonObject(m.name);
            boolean en = o.has("enabled") && o.get("enabled").getAsBoolean();
            if (en != m.enabled) m.toggle();
            if (o.has("key")) m.key = o.get("key").getAsInt();
            if (o.has("nums")) o.getAsJsonObject("nums").entrySet().forEach(e -> {
                if (m.nums.containsKey(e.getKey())) m.nums.put(e.getKey(), e.getValue().getAsDouble());
            });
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

    /** Kod do wyslania komus (kopiowany do schowka). */
    public static String export() {
        try {
            JsonObject r = toJson();
            r.remove("_friends");
            r.addProperty("_owner", MinecraftClient.getInstance().getSession().getUsername());
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            try (GZIPOutputStream gz = new GZIPOutputStream(bo)) {
                gz.write(COMPACT.toJson(r).getBytes(StandardCharsets.UTF_8));
            }
            return "AST-" + Base64.getUrlEncoder().withoutPadding().encodeToString(bo.toByteArray());
        } catch (Exception e) { return ""; }
    }

    /** Zwraca nick wlasciciela configu albo null gdy kod jest zly. */
    public static String importCode(String code) {
        try {
            code = code.trim();
            if (!code.startsWith("AST-")) return null;
            byte[] gz = Base64.getUrlDecoder().decode(code.substring(4));
            String json = new String(new GZIPInputStream(new ByteArrayInputStream(gz)).readAllBytes(), StandardCharsets.UTF_8);
            JsonObject r = JsonParser.parseString(json).getAsJsonObject();
            fromJson(r);
            save("default");
            return r.has("_owner") ? r.get("_owner").getAsString() : "nieznany";
        } catch (Exception e) { return null; }
    }
}
