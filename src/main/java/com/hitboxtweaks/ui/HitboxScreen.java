package com.hitboxtweaks.ui;

import com.hitboxtweaks.HitboxClient;
import com.hitboxtweaks.HitboxConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

/**
 * Меню налаштувань з живим превью хітбокса.
 * Розкладка обчислюється від розміру вікна, тож тримається на будь-якому масштабі GUI.
 */
public class HitboxScreen extends Screen {

    private static final int PAD = 12;
    private static final int HEADER_H = 38;
    private static final int ROW_H = 20;
    private static final int ICON_H = 20;

    private static final String GITHUB_URL = "https://github.com/mushraisin";
    private static final String TELEGRAM_URL = "https://t.me/mushbarry";
    private static final Identifier GITHUB_ICON = new Identifier("hitboxtweaks", "textures/gui/github.png");
    private static final Identifier TELEGRAM_ICON = new Identifier("hitboxtweaks", "textures/gui/telegram.png");

    private final Screen parent;

    private ToggleWidget enabledToggle;
    private ToggleWidget teamToggle;
    private ModSlider widthSlider;
    private ModSlider heightSlider;
    private ModButton resetBtn;
    private ModButton stealthBtn;
    private ModButton doneBtn;
    private IconButton githubBtn;
    private IconButton telegramBtn;

    // розкладка
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int previewX;
    private int previewY;
    private int previewW;
    private int previewH;
    private int sliderY1;
    private int sliderY2;
    private int resultY;
    private int teamY;
    private int actionsY;
    private int doneY;
    private int creditY;

    // анімації
    private float openAnim;
    private float shownWidth = 1.0f;
    private float shownHeight = 1.0f;
    private float time;
    private long lastFrameNanos = System.nanoTime();
    private int animOffset;

    public HitboxScreen(Screen parent) {
        super(Text.translatable("screen.hitboxtweaks.title"));
        this.parent = parent;
    }

    // ---------------------------------------------------------------- init

    @Override
    protected void init() {
        HitboxConfig cfg = HitboxConfig.get();

        panelW = MathHelper.clamp(this.width - 40, 260, 400);
        panelH = MathHelper.clamp(this.height - 40, 220, 348);
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;

        int contentX = panelX + PAD;
        int contentW = panelW - PAD * 2;

        creditY = panelY + panelH - PAD - ICON_H;
        doneY = creditY - 8 - ROW_H - 2;
        actionsY = doneY - 6 - ROW_H;

        int contentTop = panelY + HEADER_H + 10;
        previewX = contentX;
        previewW = MathHelper.clamp(contentW * 40 / 100, 90, 150);
        previewY = contentTop;
        previewH = Math.max(60, actionsY - 10 - contentTop);

        int rightX = contentX + previewW + 10;
        int rightW = contentW - previewW - 10;

        sliderY1 = contentTop + 2;
        sliderY2 = sliderY1 + ROW_H + 6;
        resultY = sliderY2 + ROW_H + 9;
        teamY = resultY + 14;

        shownWidth = cfg.widthScale;
        shownHeight = cfg.heightScale;

        enabledToggle = new ToggleWidget(panelX + panelW - PAD - 38, panelY + 11, 38, 16,
                Text.translatable("screen.hitboxtweaks.toggle"), () -> HitboxConfig.get().enabled,
                b -> {
                    cfg.enabled = !cfg.enabled;
                    cfg.save();
                    HitboxClient.refreshHitboxes();
                });
        addDrawableChild(enabledToggle);

        widthSlider = new ModSlider(rightX, sliderY1, rightW, ROW_H, "screen.hitboxtweaks.width",
                HitboxConfig.MIN_SCALE, HitboxConfig.MAX_WIDTH_SCALE, cfg.widthScale, v -> {
            cfg.widthScale = v;
            cfg.save();
            HitboxClient.refreshHitboxes();
        });
        addDrawableChild(widthSlider);

        heightSlider = new ModSlider(rightX, sliderY2, rightW, ROW_H, "screen.hitboxtweaks.height",
                HitboxConfig.MIN_SCALE, HitboxConfig.MAX_HEIGHT_SCALE, cfg.heightScale, v -> {
            cfg.heightScale = v;
            cfg.save();
            HitboxClient.refreshHitboxes();
        });
        addDrawableChild(heightSlider);

        teamToggle = new ToggleWidget(rightX + rightW - 38, teamY, 38, 16,
                Text.translatable("screen.hitboxtweaks.teammates"), () -> HitboxConfig.get().ignoreTeammates,
                b -> {
                    cfg.ignoreTeammates = !cfg.ignoreTeammates;
                    cfg.save();
                    HitboxClient.refreshHitboxes();
                });
        addDrawableChild(teamToggle);

        int resetW = Math.max(70, contentW * 34 / 100);
        resetBtn = new ModButton(contentX, actionsY, resetW, ROW_H,
                Text.translatable("screen.hitboxtweaks.reset"), false, b -> {
            cfg.reset();
            widthSlider.setFloatValue(cfg.widthScale);
            heightSlider.setFloatValue(cfg.heightScale);
            HitboxClient.refreshHitboxes();
        });
        addDrawableChild(resetBtn);

        stealthBtn = new ModButton(contentX + resetW + 8, actionsY, contentW - resetW - 8, ROW_H,
                Text.translatable("screen.hitboxtweaks.stealth"), false, b -> {
            HitboxClient.enableStealth();
            close();
        });
        addDrawableChild(stealthBtn);

        doneBtn = new ModButton(contentX, doneY, contentW, ROW_H + 2,
                Text.translatable("gui.done"), false, b -> close());
        addDrawableChild(doneBtn);

        int iconRight = contentX + contentW - ICON_H;
        telegramBtn = new IconButton(iconRight, creditY, TELEGRAM_ICON, TELEGRAM_URL,
                Text.literal("t.me/mushbarry"), this);
        addDrawableChild(telegramBtn);
        githubBtn = new IconButton(iconRight - ICON_H - 4, creditY, GITHUB_ICON, GITHUB_URL,
                Text.literal("github.com/mushraisin"), this);
        addDrawableChild(githubBtn);
    }

    // -------------------------------------------------------------- рендер

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        updateAnimations();
        drawPanel(ctx);                            // фон і панель
        super.render(ctx, mouseX, mouseY, delta);  // віджети
        renderPreview(ctx, mouseX, mouseY);
    }

    private void updateAnimations() {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastFrameNanos) / 1_000_000_000.0f);
        lastFrameNanos = now;
        time += dt;

        openAnim = Theme.approach(openAnim, 1.0f, 11.0f, dt);
        animOffset = Math.round((1.0f - Theme.easeOutCubic(openAnim)) * 16.0f);

        HitboxConfig cfg = HitboxConfig.get();
        shownWidth = Theme.approach(shownWidth, cfg.widthScale, 14.0f, dt);
        shownHeight = Theme.approach(shownHeight, cfg.heightScale, 14.0f, dt);

        offset(enabledToggle, panelY + 11);
        offset(widthSlider, sliderY1);
        offset(heightSlider, sliderY2);
        offset(teamToggle, teamY);
        offset(resetBtn, actionsY);
        offset(stealthBtn, actionsY);
        offset(doneBtn, doneY);
        offset(githubBtn, creditY);
        offset(telegramBtn, creditY);
    }

    private void offset(ClickableWidget widget, int baseY) {
        if (widget != null) widget.setY(baseY + animOffset);
    }

    private void drawPanel(DrawContext ctx) {
        float eased = Theme.easeOutCubic(openAnim);
        ctx.fill(0, 0, this.width, this.height, Theme.withAlpha(0xB4000000, eased));

        HitboxConfig cfg = HitboxConfig.get();
        int px = panelX;
        int py = panelY + animOffset;
        int contentX = px + PAD;
        int contentW = panelW - PAD * 2;

        Theme.shadow(ctx, px, py, panelW, panelH, 8, 5, eased);
        Theme.panel(ctx, px, py, panelW, panelH, 8,
                Theme.withAlpha(Theme.PANEL, eased), Theme.withAlpha(Theme.PANEL_BORDER, eased));

        Theme.roundRect(ctx, px + 1, py + 1, panelW - 2, HEADER_H - 4, 7, Theme.withAlpha(Theme.HEADER, eased));
        ctx.fill(px + 1, py + HEADER_H - 8, px + panelW - 1, py + HEADER_H - 1, Theme.withAlpha(Theme.HEADER, eased));
        ctx.fill(contentX, py + HEADER_H - 1, px + panelW - PAD, py + HEADER_H, Theme.withAlpha(Theme.DIVIDER, eased));

        int titleW = this.textRenderer.getWidth(this.title);
        ctx.fill(contentX, py + 26, contentX + Math.round(titleW * eased), py + 27, Theme.withAlpha(Theme.ACCENT, eased));
        ctx.drawTextWithShadow(this.textRenderer, this.title, contentX, py + 14, Theme.withAlpha(Theme.TEXT, eased));

        Text status = Text.translatable(cfg.enabled ? "screen.hitboxtweaks.on" : "screen.hitboxtweaks.off");
        int statusX = px + panelW - PAD - 38 - 6 - this.textRenderer.getWidth(status);
        if (statusX > contentX + titleW + 8) {
            ctx.drawTextWithShadow(this.textRenderer, status, statusX, py + 15,
                    Theme.withAlpha(cfg.enabled ? Theme.GREEN : Theme.OFFLINE, eased));
        }

        // рамка превью
        Theme.panel(ctx, previewX, py + (previewY - panelY), previewW, previewH, 5,
                Theme.withAlpha(0xFF0C0C11, eased), Theme.withAlpha(Theme.FIELD_BORDER, eased));

        // підсумкові розміри
        Text result = Text.translatable("screen.hitboxtweaks.result",
                String.format("%.2f", HitboxConfig.BASE_WIDTH * shownWidth),
                String.format("%.2f", HitboxConfig.BASE_HEIGHT * shownHeight));
        int rightX = contentX + previewW + 10;
        ctx.drawTextWithShadow(this.textRenderer, result, rightX, py + (resultY - panelY),
                Theme.withAlpha(Theme.ACCENT, eased));

        // підпис перемикача союзників
        Text team = Text.translatable("screen.hitboxtweaks.teammates");
        int teamMax = contentW - previewW - 10 - 44;
        ctx.drawTextWithShadow(this.textRenderer, this.textRenderer.trimToWidth(team.getString(), teamMax),
                rightX, py + (teamY - panelY) + 4, Theme.withAlpha(Theme.TEXT_DIM, eased));

        // підпис автора
        int creditRowY = py + (creditY - panelY);
        ctx.fill(contentX, creditRowY - 6, px + panelW - PAD, creditRowY - 5, Theme.withAlpha(Theme.DIVIDER, eased));
        Text by = Text.translatable("screen.hitboxtweaks.credits");
        if (this.textRenderer.getWidth(by) < contentW - ICON_H * 2 - 12) {
            ctx.drawTextWithShadow(this.textRenderer, by, contentX, creditRowY + 6,
                    Theme.withAlpha(Theme.TEXT_DIM, eased));
        }
    }

    /** Модель гравця й дві рамки: ванільний хітбокс і поточний. */
    private void renderPreview(DrawContext ctx, int mouseX, int mouseY) {
        float eased = Theme.easeOutCubic(openAnim);
        int py = previewY + animOffset;
        int cx = previewX + previewW / 2;
        int bottom = py + previewH - 14;
        int top = py + 12;

        AbstractClientPlayerEntity player = this.client == null ? null : this.client.player;

        // масштаб моделі підбираємо так, щоб найбільший можливий хітбокс усе одно вліз
        float usable = (bottom - top) / (HitboxConfig.MAX_HEIGHT_SCALE * 0.55f + 1.0f);
        int size = Math.max(8, Math.round(usable / 1.9f * 1.9f));
        size = Math.max(10, Math.min(size, (bottom - top) / 3));

        float modelH = size * 1.9f;
        float modelW = size * 0.62f;
        int feetY = bottom;

        if (player != null) {
            ctx.enableScissor(previewX + 1, py + 1, previewX + previewW - 1, py + previewH - 1);
            InventoryScreen.drawEntity(ctx, cx, feetY, size,
                    (float) cx - mouseX, (float) feetY - modelH * 0.7f - mouseY, player);
            ctx.disableScissor();
        } else {
            ctx.drawCenteredTextWithShadow(this.textRenderer,
                    Text.translatable("screen.hitboxtweaks.no_player"), cx, py + previewH / 2 - 4,
                    Theme.withAlpha(Theme.TEXT_DIM, eased));
        }

        // ванільний хітбокс — тьмяна рамка
        drawBox(ctx, cx, feetY, Math.round(modelW), Math.round(modelH),
                Theme.withAlpha(0x66FFFFFF, eased));

        // поточний хітбокс — акцентна рамка, ледь пульсує
        float pulse = 0.75f + 0.25f * MathHelper.sin(time * 2.4f);
        int w = Math.round(modelW * shownWidth);
        int h = Math.round(modelH * shownHeight);
        drawBox(ctx, cx, feetY, w, h, Theme.withAlpha(Theme.ACCENT, pulse * eased));

        // множники під превью
        Text scaleText = Text.literal(String.format("×%.2f  /  ×%.2f", shownWidth, shownHeight));
        ctx.drawCenteredTextWithShadow(this.textRenderer, scaleText, cx, py + previewH - 11,
                Theme.withAlpha(Theme.TEXT_DIM, eased));
    }

    /** Рамка в 1px, що росте вгору від "ніг". */
    private void drawBox(DrawContext ctx, int centerX, int feetY, int w, int h, int color) {
        int x1 = centerX - w / 2;
        int x2 = x1 + w;
        int y1 = feetY - h;
        ctx.fill(x1, y1, x2, y1 + 1, color);
        ctx.fill(x1, feetY - 1, x2, feetY, color);
        ctx.fill(x1, y1, x1 + 1, feetY, color);
        ctx.fill(x2 - 1, y1, x2, feetY, color);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode != GLFW.GLFW_KEY_ESCAPE
                && HitboxClient.openMenuKey() != null
                && HitboxClient.openMenuKey().matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        HitboxConfig.get().save();
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
