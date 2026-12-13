package runner;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Простой парсер аргументов: --key value.
 */
public final class CliOptions {

    private final Map<String, String> values = new LinkedHashMap<>();

    private CliOptions() {}

    public static CliOptions parse(String[] args) {
        CliOptions o = new CliOptions();
        for (int i = 0; i < args.length; i++) {
            String a = args[i];
            if (!a.startsWith("--"))
                throw new IllegalArgumentException("ожидался --key, получено: " + a);
            String key = a.substring(2);
            if (key.isEmpty())
                throw new IllegalArgumentException("пустой ключ: " + a);

            if (i + 1 >= args.length || args[i + 1].startsWith("--"))
                throw new IllegalArgumentException("--" + key + " требует значения");

            o.values.put(key, args[++i]);
        }
        return o;
    }

    public String get(String key, String def) {
        return values.getOrDefault(key, def);
    }

    public int getInt(String key, int def) {
        String v = values.get(key);
        if (v == null) return def;
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("--" + key + " должен быть int, получено: " + v);
        }
    }

    public boolean has(String key) {
        return values.containsKey(key);
    }
}