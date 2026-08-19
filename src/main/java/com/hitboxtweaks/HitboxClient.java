package com.hitboxtweaks;

import com.hitboxtweaks.mixin.GameOptionsAccessor;
import com.hitboxtweaks.ui.HitboxScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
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
    /** Повний список клавіш гри до того, як ми щось приховали. */
    private static KeyBinding[] originalAllKeys;
    /** Стан акорду минулого тіка — щоб меню відкривалось один раз на натискання. */
    private static boolean chordWasDown;

    public static KeyBinding openMenuKey() {
        return openMenuKey;
    }

    @Override
    public void onInitializeClient() {
        HitboxConfig cfg = HitboxConfig.get();

        // У прихованому режимі клавіша не реєструється взагалі —
        // тоді її немає ні в «Управлінні», ні в options.txt.
        if (!cfg.stealth) {
            openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                    "key.hitboxtweaks.open_menu",
                    InputUtil.Type.KEYSYM,
                    GLFW.GLFW_KEY_LEFT_BRACKET,
                    "key.categories.hitboxtweaks"
            ));
        }

        HitboxCommands.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (openMenuKey != null) {
                while (openMenuKey.wasPressed()) {
                    client.setScreen(new HitboxScreen(client.currentScreen));
                }
            }
            tickStealthChord(client);
        });

        LOGGER.info("[HitboxTweaks] завантажено{}", cfg.stealth ? " (прихований режим)" : "");
    }

    /**
     * У прихованому режимі меню відкривається акордом Ctrl+Alt+H.
     * Це не KeyBinding, тому комбінації немає ні в «Управлінні», ні в options.txt —
     * на екрані нічого не видно, поки ти сам її не натиснеш.
     */
    private static void tickStealthChord(MinecraftClient client) {
        if (!HitboxConfig.get().stealth || client.currentScreen != null) {
            chordWasDown = false;
            return;
        }

        long window = client.getWindow().getHandle();
        boolean down = (InputUtil.isKeyPressed(window, GLFW.GLFW_KEY_LEFT_CONTROL)
                || InputUtil.isKeyPressed(window, GLFW.GLFW_KEY_RIGHT_CONTROL))
                && (InputUtil.isKeyPressed(window, GLFW.GLFW_KEY_LEFT_ALT)
                || InputUtil.isKeyPressed(window, GLFW.GLFW_KEY_RIGHT_ALT))
                && InputUtil.isKeyPressed(window, GLFW.GLFW_KEY_H);

        if (down && !chordWasDown) {
            client.setScreen(new HitboxScreen(client.currentScreen));
        }
        chordWasDown = down;
    }

    /**
     * Просить клієнт перерахувати хітбокси гравців — інакше нові розміри
     * застосувалися б лише після наступного оновлення пози.
     */
    public static void refreshHitboxes() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) return;
        for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
            player.calculateDimensions();
        }
    }

    /** Прибирає або повертає клавішу в екрані «Управління» без перезапуску гри. */
    public static void applyStealthToControls(boolean stealth) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options == null || openMenuKey == null) return;

        GameOptionsAccessor options = (GameOptionsAccessor) (Object) client.options;
        if (originalAllKeys == null) {
            originalAllKeys = options.getAllKeys();
        }

        if (stealth) {
            List<KeyBinding> kept = new ArrayList<>(Arrays.asList(options.getAllKeys()));
            kept.remove(openMenuKey);
            options.setAllKeys(kept.toArray(new KeyBinding[0]));
        } else {
            options.setAllKeys(originalAllKeys);
        }
    }

    /** Вмикає прихований режим: функціонал off, клавіша зникає з «Управління». */
    public static void enableStealth() {
        HitboxConfig cfg = HitboxConfig.get();
        cfg.stealth = true;
        cfg.enabled = false;
        cfg.save();
        applyStealthToControls(true);
        refreshHitboxes();
        LOGGER.info("[HitboxTweaks] прихований режим увімкнено");
    }

    /** Повертає мод із прихованого режиму (через /hitbox). */
    public static void disableStealth() {
        HitboxConfig cfg = HitboxConfig.get();
        cfg.stealth = false;
        cfg.enabled = true;
        cfg.save();
        applyStealthToControls(false);
        refreshHitboxes();
        LOGGER.info("[HitboxTweaks] прихований режим вимкнено");
    }
}
