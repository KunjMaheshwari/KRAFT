package craft.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Settings {
    private final Properties values;
    private Settings(Properties values) { this.values = values; }

    public static Settings load(Path file) throws IOException {
        if (!Files.exists(file)) throw new IOException("Settings file not found: " + file);
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file)) { p.load(in); }
        return new Settings(p);
    }
    public String get(String key, String fallback) { return values.getProperty(key, fallback).trim(); }
    public int getInt(String key, int fallback) {
        try { return Integer.parseInt(get(key, String.valueOf(fallback))); }
        catch (NumberFormatException e) { return fallback; }
    }
    public boolean getBoolean(String key, boolean fallback) {
        return Boolean.parseBoolean(get(key, String.valueOf(fallback)));
    }
}
