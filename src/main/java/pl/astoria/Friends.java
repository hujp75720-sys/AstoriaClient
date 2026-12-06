package pl.astoria;

import java.util.ArrayList;
import java.util.List;

public class Friends {
    public static final List<String> list = new ArrayList<>();

    public static boolean is(String name) {
        for (String f : list) if (f.equalsIgnoreCase(name)) return true;
        return false;
    }

    public static void add(String name) {
        name = name.trim();
        if (!name.isEmpty() && !is(name)) list.add(name);
    }

    public static void remove(String name) { list.removeIf(f -> f.equalsIgnoreCase(name)); }
}
