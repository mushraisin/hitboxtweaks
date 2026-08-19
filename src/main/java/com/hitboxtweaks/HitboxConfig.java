package com.hitboxtweaks;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Конфіг мода. Файл: config/hitboxtweaks.json
 */
public class HitboxConfig {

    /** Ванільні розміри гравця. */
    public static final float BASE_WIDTH = 0.6f;
    public static final float BASE_HEIGHT = 1.8f;

    public static final float MIN_SCALE = 1.0f;
    public static final float MAX_WIDTH_SCALE = 4.0f;
    public static final float MAX_HEIGHT_SCALE = 3.0f;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("hitboxtweaks.json");
    private static HitboxConfig INSTANCE;

    /** Головний вимикач. */
    public boolean enabled = true;
    /** Множник ширини коробки прицілювання. */
    public float widthScale = 1.0f;
    /** Множник висоти коробки прицілювання. */
    public float heightScale = 1.0f;
    /** Не чіпати гравців зі своєї команди. */
    public boolean ignoreTeammates = false;
    /** Ніки, яких мод не чіпає. */
    public List<String> ignoredPlayers = new ArrayList<>();

    private transient Set<String> ignoredLower;

    public static HitboxConfig get() {
        if (INSTANCE == null) {
            INSTANCE = load();
        }
        return INSTANCE;
    }

    private static HitboxConfig load() {
        if (Files.exists(PATH)) {
            try {
                HitboxConfig cfg = GSON.fromJson(Files.readString(PATH, StandardCharsets.UTF_8), HitboxConfig.class);
                if (cfg != null) {
                    cfg.sanitize();
                    return cfg;
                }
            } catch (Exception e) {
                HitboxClient.LOGGER.error("[HitboxTweaks] не вдалося прочитати hitboxtweaks.json, беру дефолт", e);
            }
        }
        HitboxConfig cfg = new HitboxConfig();
        cfg.save();
        return cfg;
    }

    private void sanitize() {
        widthScale = clamp(widthScale, MIN_SCALE, MAX_WIDTH_SCALE);
        heightScale = clamp(heightScale, MIN_SCALE, MAX_HEIGHT_SCALE);
        if (ignoredPlayers == null) ignoredPlayers = new ArrayList<>();
        ignoredPlayers.removeIf(p -> p == null || p.isBlank());
        ignoredLower = null;
    }

    private static float clamp(float v, float min, float max) {
        if (Float.isNaN(v)) return min;
        return Math.max(min, Math.min(max, v));
    }

    public void save() {
        sanitize();
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(this), StandardCharsets.UTF_8);
        } catch (IOException e) {
            HitboxClient.LOGGER.error("[HitboxTweaks] не вдалося зберегти hitboxtweaks.json", e);
        }
    }

    /** Чи змінює мод щось прямо зараз. */
    public boolean isActive() {
        return enabled
                && !HitboxClient.isKilled()
                && (widthScale != 1.0f || heightScale != 1.0f);
    }

    // ------------------------------------------------------------ винятки

    private Set<String> ignoredLower() {
        if (ignoredLower == null) {
            Set<String> set = new HashSet<>(Math.max(4, ignoredPlayers.size() * 2));
            for (String p : ignoredPlayers) {
                if (p != null && !p.isBlank()) set.add(p.trim().toLowerCase(Locale.ROOT));
            }
            ignoredLower = set;
        }
        return ignoredLower;
    }

    public boolean isIgnored(String name) {
        return name != null && ignoredLower().contains(name.trim().toLowerCase(Locale.ROOT));
    }

    public boolean addIgnored(String name) {
        if (name == null) return false;
        String trimmed = name.trim();
        if (trimmed.isEmpty() || isIgnored(trimmed)) return false;
        ignoredPlayers.add(trimmed);
        ignoredLower = null;
        save();
        return true;
    }

    public boolean removeIgnored(String name) {
        boolean removed = ignoredPlayers.removeIf(p -> p.equalsIgnoreCase(name.trim()));
        if (removed) {
            ignoredLower = null;
            save();
        }
        return removed;
    }

    public float resultWidth() {
        return BASE_WIDTH * widthScale;
    }

    public float resultHeight() {
        return BASE_HEIGHT * heightScale;
    }

    public void reset() {
        widthScale = 1.0f;
        heightScale = 1.0f;
        save();
    }
}
