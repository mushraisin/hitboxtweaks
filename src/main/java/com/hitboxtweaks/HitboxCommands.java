package com.hitboxtweaks;

import com.hitboxtweaks.ui.HitboxScreen;
import com.mojang.brigadier.arguments.FloatArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Клієнтські команди /hitbox — єдиний спосіб повернути мод із прихованого режиму.
 */
public final class HitboxCommands {

    private HitboxCommands() {
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
                ClientCommandManager.literal("hitbox")
                        .executes(ctx -> {
                            HitboxConfig cfg = HitboxConfig.get();
                            if (cfg.stealth) {
                                HitboxClient.disableStealth();
                                feedback(ctx.getSource(), Text.literal("Прихований режим вимкнено, меню знову доступне")
                                        .formatted(Formatting.GREEN));
                            } else {
                                openMenu();
                            }
                            return 1;
                        })
                        .then(ClientCommandManager.literal("toggle")
                                .executes(ctx -> {
                                    HitboxConfig cfg = HitboxConfig.get();
                                    cfg.enabled = !cfg.enabled;
                                    cfg.save();
                                    HitboxClient.refreshHitboxes();
                                    feedback(ctx.getSource(), cfg.enabled
                                            ? Text.literal("Увімкнено").formatted(Formatting.GREEN)
                                            : Text.literal("Вимкнено").formatted(Formatting.RED));
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("width")
                                .then(ClientCommandManager.argument("scale", FloatArgumentType.floatArg(
                                                HitboxConfig.MIN_SCALE, HitboxConfig.MAX_WIDTH_SCALE))
                                        .executes(ctx -> {
                                            HitboxConfig cfg = HitboxConfig.get();
                                            cfg.widthScale = FloatArgumentType.getFloat(ctx, "scale");
                                            cfg.save();
                                            HitboxClient.refreshHitboxes();
                                            feedback(ctx.getSource(), sizeText(cfg));
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("height")
                                .then(ClientCommandManager.argument("scale", FloatArgumentType.floatArg(
                                                HitboxConfig.MIN_SCALE, HitboxConfig.MAX_HEIGHT_SCALE))
                                        .executes(ctx -> {
                                            HitboxConfig cfg = HitboxConfig.get();
                                            cfg.heightScale = FloatArgumentType.getFloat(ctx, "scale");
                                            cfg.save();
                                            HitboxClient.refreshHitboxes();
                                            feedback(ctx.getSource(), sizeText(cfg));
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("reset")
                                .executes(ctx -> {
                                    HitboxConfig.get().reset();
                                    HitboxClient.refreshHitboxes();
                                    feedback(ctx.getSource(), Text.literal("Скинуто до ванільних розмірів")
                                            .formatted(Formatting.GREEN));
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("stealth")
                                .executes(ctx -> {
                                    HitboxClient.enableStealth();
                                    feedback(ctx.getSource(), Text.literal("Прихований режим: повернути — /hitbox")
                                            .formatted(Formatting.YELLOW));
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("menu")
                                .executes(ctx -> {
                                    openMenu();
                                    return 1;
                                }))));
    }

    private static Text sizeText(HitboxConfig cfg) {
        return Text.literal(String.format("Хітбокс: %.2f × %.2f блоків", cfg.resultWidth(), cfg.resultHeight()))
                .formatted(Formatting.WHITE);
    }

    private static void feedback(FabricClientCommandSource source, Text text) {
        source.sendFeedback(Text.literal("[HitboxTweaks] ").formatted(Formatting.AQUA).append(text));
    }

    private static void openMenu() {
        MinecraftClient client = MinecraftClient.getInstance();
        client.execute(() -> client.setScreen(new HitboxScreen(null)));
    }
}
