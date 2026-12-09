package com.medibridge.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads configuration from .env file (if present) and OS environment variables.
 */
public final class EnvLoader {
    private static final Map<String, String> DOT_ENV = new HashMap<>();

    static {
        loadDotEnv(Path.of(".env"));
    }

    private EnvLoader() {}

    public static void loadDotEnv(Path path) {
        if (!Files.exists(path)) return;
        try {
            for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
                int eq = trimmed.indexOf('=');
                if (eq <= 0) continue;
                String key = trimmed.substring(0, eq).trim();
                String val = trimmed.substring(eq + 1).trim();
                if ((val.startsWith("\"") && val.endsWith("\"")) || (val.startsWith("'") && val.endsWith("'"))) {
                    val = val.substring(1, val.length() - 1);
                }
                DOT_ENV.put(key, val);
            }
        } catch (IOException ignored) {
            // Best-effort .env loading
        }
    }

    public static String get(String key) {
        String sys = System.getenv(key);
        if (sys != null && !sys.isBlank()) return sys.trim();
        String envVal = DOT_ENV.get(key);
        return (envVal != null && !envVal.isBlank()) ? envVal.trim() : null;
    }

    public static String getOrDefault(String key, String fallback) {
        String val = get(key);
        return val != null ? val : fallback;
    }
}
