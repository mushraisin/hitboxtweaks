package com.hitboxtweaks;

import com.hitboxtweaks.mixin.GameOptionsAccessor;
import com.hitboxtweaks.ui.HitboxScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class HitboxClient implements ClientModInitializer {

    public static final String MOD_ID = "hitboxtweaks";
    public static final Logger LOGGER = LoggerFactory.getLogger("HitboxTweaks");

    private static KeyBinding openMenuKey;
    /** Список клавіш гри до того, як ми прибрали свою. */
    private static KeyBinding[] originalAllKeys;

    /**
     * Повне вимкнення до перезапуску клієнта. Не зберігається у файл навмисно:
     * після рестарту мод має працювати як звичайно.
     */
    private static volatile boolean killed;

    public static boolean isKilled() {
        return killed;
    }

    public static KeyBinding openMenuKey() {
        return killed ? null : openMenuKey;
    }

    @Override
    public void onInitializeClient() {
        HitboxConfig.get();

        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.hitboxtweaks.open_menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_LEFT_BRACKET,
                "key.categories.hitboxtweaks"
        ));

        HitboxCommands.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (killed || openMenuKey == null) {
                return;
            }
            while (openMenuKey.wasPressed()) {
                client.setScreen(new HitboxScreen(client.currentScreen));
            }
        });

        LOGGER.info("[HitboxTweaks] завантажено");
    }

    /**
     * Вимикає мод повністю до перезапуску клієнта:
     * ефект на хітбокси, меню, бінд в «Управлінні» та команди /hitbox.
     */
    public static void killUntilRestart() {
        if (killed) return;
        killed = true;

        MinecraftClient client = MinecraftClient.getInstance();

        // клавіша зникає з екрана «Управління» і не потрапляє в options.txt
        if (client.options != null && openMenuKey != null) {
            GameOptionsAccessor options = (GameOptionsAccessor) (Object) client.options;
            if (originalAllKeys == null) {
                originalAllKeys = options.getAllKeys();
            }
            List<KeyBinding> kept = new ArrayList<>(Arrays.asList(options.getAllKeys()));
            kept.remove(openMenuKey);
            options.setAllKeys(kept.toArray(new KeyBinding[0]));
        }

        // якщо меню відкрите — закриваємо
        if (client.currentScreen instanceof HitboxScreen) {
            client.setScreen(null);
        }

        LOGGER.info("[HitboxTweaks] вимкнено до перезапуску клієнта");
    }
}
