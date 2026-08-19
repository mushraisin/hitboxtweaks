package com.hitboxtweaks;

import com.hitboxtweaks.ui.HitboxScreen;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Клієнтські команди /hitbox.
 *
 * Уся гілка команд має requires(!killed): після повного вимкнення команда
 * зникає і з підказок, і з виконання — до перезапуску клієнта.
 */
public final class HitboxCommands {

    private HitboxCommands() {
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
                ClientCommandManager.literal("hitbox")
                        .requires(source -> !HitboxClient.isKilled())
                        .executes(ctx -> {
                            openMenu();
                            return 1;
                        })
                        .then(ClientCommandManager.literal("toggle")
                                .executes(ctx -> {
                                    HitboxConfig cfg = HitboxConfig.get();
                                    cfg.enabled = !cfg.enabled;
                                    cfg.save();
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
                                            feedback(ctx.getSource(), sizeText(cfg));
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("ignore")
                                .then(ClientCommandManager.literal("add")
                                        .then(ClientCommandManager.argument("nick", StringArgumentType.word())
                                                .executes(ctx -> {
                                                    String nick = StringArgumentType.getString(ctx, "nick");
                                                    boolean added = HitboxConfig.get().addIgnored(nick);
                                                    feedback(ctx.getSource(), added
                                                            ? Text.literal("Виняток додано: " + nick).formatted(Formatting.GREEN)
                                                            : Text.literal(nick + " вже у винятках").formatted(Formatting.YELLOW));
                                                    return 1;
                                                })))
                                .then(ClientCommandManager.literal("remove")
                                        .then(ClientCommandManager.argument("nick", StringArgumentType.word())
                                                .executes(ctx -> {
                                                    String nick = StringArgumentType.getString(ctx, "nick");
                                                    boolean removed = HitboxConfig.get().removeIgnored(nick);
                                                    feedback(ctx.getSource(), removed
                                                            ? Text.literal("Виняток прибрано: " + nick).formatted(Formatting.GREEN)
                                                            : Text.literal(nick + " немає у винятках").formatted(Formatting.YELLOW));
                                                    return 1;
                                                })))
                                .then(ClientCommandManager.literal("list")
                                        .executes(ctx -> {
                                            HitboxConfig cfg = HitboxConfig.get();
                                            feedback(ctx.getSource(), cfg.ignoredPlayers.isEmpty()
                                                    ? Text.literal("Винятків немає").formatted(Formatting.GRAY)
                                                    : Text.literal(String.join(", ", cfg.ignoredPlayers)).formatted(Formatting.WHITE));
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("reset")
                                .executes(ctx -> {
                                    HitboxConfig.get().reset();
                                    feedback(ctx.getSource(), Text.literal("Скинуто до ванільних розмірів")
                                            .formatted(Formatting.GREEN));
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("off")
                                .executes(ctx -> {
                                    feedback(ctx.getSource(), Text.literal(
                                            "Мод вимкнено повністю. Запрацює після перезапуску клієнта.")
                                            .formatted(Formatting.YELLOW));
                                    HitboxClient.killUntilRestart();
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
        if (HitboxClient.isKilled()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        client.execute(() -> client.setScreen(new HitboxScreen(null)));
    }
}
