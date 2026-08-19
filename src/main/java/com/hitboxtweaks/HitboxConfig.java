package com.hitboxtweaks;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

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

    /** Головний вимикач: false — мод не змінює нічого взагалі. */
    public boolean enabled = true;
    /** Множник ширини хітбокса інших гравців. */
    public float widthScale = 1.0f;
    /** Множник висоти хітбокса інших гравців. */
    public float heightScale = 1.0f;
    /** Не чіпати гравців у своїй команді (за кольором скорборда). */
    public boolean ignoreTeammates = false;
    /**
     * Прихований режим: функціонал вимкнено, клавіша прибрана з «Управління».
     * Повернути можна командою /hitbox.
     */
    public boolean stealth = false;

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

    /** Чи змінює мод хітбокси прямо зараз. */
    public boolean isActive() {
        return enabled && !stealth && (widthScale != 1.0f || heightScale != 1.0f);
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
