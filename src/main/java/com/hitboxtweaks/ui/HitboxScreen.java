package com.hitboxtweaks.ui;

import com.hitboxtweaks.HitboxClient;
import com.hitboxtweaks.HitboxConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Меню налаштувань: превью хітбокса, слайдери, список винятків і кнопка повного вимкнення.
 * Розкладка обчислюється від розміру вікна, тож тримається на будь-якому масштабі GUI.
 */
public class HitboxScreen extends Screen {

    private static final int PAD = 12;
    private static final int HEADER_H = 38;
    private static final int ROW_H = 20;
    private static final int ICON_H = 20;
    private static final int LIST_ROW_H = 20;

    /** Ванільний гравець: 0.6 × 1.8 блока. drawEntity малює один блок як `size` пікселів. */
    private static final float BLOCK_W = HitboxConfig.BASE_WIDTH;
    private static final float BLOCK_H = HitboxConfig.BASE_HEIGHT;
    /** Наскільки нижче центру переданого прямокутника опиняються ноги моделі. */
    private static final float FEET_OFFSET = BLOCK_H / 2.0f + 0.0625f;

    private static final String GITHUB_URL = "https://github.com/mushraisin";
    private static final String TELEGRAM_URL = "https://t.me/mushbarry";
    private static final Identifier GITHUB_ICON = Identifier.of("hitboxtweaks", "textures/gui/github.png");
    private static final Identifier TELEGRAM_ICON = Identifier.of("hitboxtweaks", "textures/gui/telegram.png");

    private final Screen parent;

    private ToggleWidget enabledToggle;
    private ToggleWidget teamToggle;
    private ModSlider widthSlider;
    private ModSlider heightSlider;
    private TextFieldWidget ignoreField;
    private ModButton ignoreAddBtn;
    private ModButton resetBtn;
    private ModButton killBtn;
    private ModButton doneBtn;
    private IconButton githubBtn;
    private IconButton telegramBtn;

    // розкладка
    private int panelX, panelY, panelW, panelH;
    private int previewX, previewY, previewW, previewH;
    private int sliderY1, sliderY2, resultY, teamY;
    private int ignoreLabelY, ignoreInputY, listTop, listBottom;
    private int actionsY, doneY, creditY;
    private int ignoreAddW;

    // анімації та стан списку
    private float openAnim;
    private float shownWidth = 1.0f;
    private float shownHeight = 1.0f;
    private float scroll, scrollTarget;
    private float[] rowHover = new float[0];
    private int hoveredRow = -1;
    private boolean hoveredRemove;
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
        panelH = MathHelper.clamp(this.height - 40, 220, 388);
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;

        int contentX = panelX + PAD;
        int contentW = panelW - PAD * 2;

        creditY = panelY + panelH - PAD - ICON_H;
        doneY = creditY - 8 - ROW_H - 2;
        actionsY = doneY - 6 - ROW_H;

        int contentTop = panelY + HEADER_H + 10;
        previewW = MathHelper.clamp(contentW * 38 / 100, 84, 140);
        previewX = contentX;
        previewY = contentTop;

        int rightX = contentX + previewW + 10;
        int rightW = contentW - previewW - 10;

        sliderY1 = contentTop;
        sliderY2 = sliderY1 + ROW_H + 6;
        resultY = sliderY2 + ROW_H + 8;
        teamY = resultY + 14;
        int topBottom = teamY + 18;
        previewH = Math.max(64, topBottom - contentTop);

        ignoreLabelY = topBottom + 8;
        ignoreInputY = ignoreLabelY + 11;
        listTop = ignoreInputY + ROW_H + 4;
        listBottom = Math.max(listTop + LIST_ROW_H, actionsY - 8);

        shownWidth = cfg.widthScale;
        shownHeight = cfg.heightScale;
        rowHover = new float[cfg.ignoredPlayers.size()];

        enabledToggle = new ToggleWidget(panelX + panelW - PAD - 38, panelY + 11, 38, 16,
                Text.translatable("screen.hitboxtweaks.toggle"), () -> HitboxConfig.get().enabled,
                b -> {
                    cfg.enabled = !cfg.enabled;
                    cfg.save();
                });
        addDrawableChild(enabledToggle);

        widthSlider = new ModSlider(rightX, sliderY1, rightW, ROW_H, "screen.hitboxtweaks.width",
                HitboxConfig.MIN_SCALE, HitboxConfig.MAX_WIDTH_SCALE, cfg.widthScale, v -> {
            cfg.widthScale = v;
            cfg.save();
        });
        addDrawableChild(widthSlider);

        heightSlider = new ModSlider(rightX, sliderY2, rightW, ROW_H, "screen.hitboxtweaks.height",
                HitboxConfig.MIN_SCALE, HitboxConfig.MAX_HEIGHT_SCALE, cfg.heightScale, v -> {
            cfg.heightScale = v;
            cfg.save();
        });
        addDrawableChild(heightSlider);

        teamToggle = new ToggleWidget(rightX + rightW - 38, teamY, 38, 16,
                Text.translatable("screen.hitboxtweaks.teammates"), () -> HitboxConfig.get().ignoreTeammates,
                b -> {
                    cfg.ignoreTeammates = !cfg.ignoreTeammates;
                    cfg.save();
                });
        addDrawableChild(teamToggle);

        ignoreAddW = MathHelper.clamp(
                this.textRenderer.getWidth(Text.translatable("screen.hitboxtweaks.add")) + 18, 44, 74);
        ignoreField = new TextFieldWidget(this.textRenderer, contentX + 5, ignoreInputY + 6,
                contentW - ignoreAddW - 8 - 10, 12, Text.translatable("screen.hitboxtweaks.ignore_nick"));
        ignoreField.setMaxLength(32);
        ignoreField.setDrawsBackground(false);
        ignoreField.setPlaceholder(Text.translatable("screen.hitboxtweaks.ignore_hint")
                .copy().styled(s -> s.withColor(Theme.TEXT_DIM & 0xFFFFFF)));
        addDrawableChild(ignoreField);

        ignoreAddBtn = new ModButton(contentX + contentW - ignoreAddW, ignoreInputY, ignoreAddW, ROW_H,
                Text.translatable("screen.hitboxtweaks.add"), true, b -> addIgnored());
        addDrawableChild(ignoreAddBtn);

        int resetW = Math.max(70, contentW * 34 / 100);
        resetBtn = new ModButton(contentX, actionsY, resetW, ROW_H,
                Text.translatable("screen.hitboxtweaks.reset"), false, b -> {
            cfg.reset();
            widthSlider.setFloatValue(cfg.widthScale);
            heightSlider.setFloatValue(cfg.heightScale);
        });
        addDrawableChild(resetBtn);

        killBtn = new ModButton(contentX + resetW + 8, actionsY, contentW - resetW - 8, ROW_H,
                Text.translatable("screen.hitboxtweaks.kill"), false, b -> {
            HitboxClient.killUntilRestart();
            close();
        });
        addDrawableChild(killBtn);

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

        clampScroll();
    }

    private void addIgnored() {
        HitboxConfig cfg = HitboxConfig.get();
        if (cfg.addIgnored(ignoreField.getText())) {
            ignoreField.setText("");
            rowHover = new float[cfg.ignoredPlayers.size()];
            scrollTarget = maxScroll();
        }
    }

    private void click() {
        if (this.client != null) {
            this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0f));
        }
    }

    // -------------------------------------------------------------- рендер

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        updateAnimations(mouseX, mouseY);
        super.render(ctx, mouseX, mouseY, delta);
        renderPreview(ctx, mouseX, mouseY);
        renderIgnoreList(ctx);
    }

    private void updateAnimations(int mouseX, int mouseY) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastFrameNanos) / 1_000_000_000.0f);
        lastFrameNanos = now;
        time += dt;

        openAnim = Theme.approach(openAnim, 1.0f, 11.0f, dt);
        animOffset = Math.round((1.0f - Theme.easeOutCubic(openAnim)) * 16.0f);

        HitboxConfig cfg = HitboxConfig.get();
        shownWidth = Theme.approach(shownWidth, cfg.widthScale, 14.0f, dt);
        shownHeight = Theme.approach(shownHeight, cfg.heightScale, 14.0f, dt);
        scroll = Theme.approach(scroll, scrollTarget, 18.0f, dt);

        if (rowHover.length != cfg.ignoredPlayers.size()) {
            rowHover = new float[cfg.ignoredPlayers.size()];
        }

        hoveredRow = -1;
        hoveredRemove = false;
        int listT = listTop + animOffset;
        int listB = listBottom + animOffset;
        if (mouseY >= listT && mouseY < listB && mouseX >= panelX + PAD && mouseX <= panelX + panelW - PAD) {
            int index = (int) ((mouseY - listT + scroll) / LIST_ROW_H);
            if (index >= 0 && index < cfg.ignoredPlayers.size()) {
                hoveredRow = index;
                hoveredRemove = mouseX >= removeX() && mouseX <= removeX() + 16;
            }
        }
        for (int i = 0; i < rowHover.length; i++) {
            rowHover[i] = Theme.approach(rowHover[i], i == hoveredRow ? 1.0f : 0.0f, 15.0f, dt);
        }

        offset(enabledToggle, panelY + 11);
        offset(widthSlider, sliderY1);
        offset(heightSlider, sliderY2);
        offset(teamToggle, teamY);
        offset(ignoreField, ignoreInputY + 6);
        offset(ignoreAddBtn, ignoreInputY);
        offset(resetBtn, actionsY);
        offset(killBtn, actionsY);
        offset(doneBtn, doneY);
        offset(githubBtn, creditY);
        offset(telegramBtn, creditY);
    }

    private void offset(ClickableWidget widget, int baseY) {
        if (widget != null) widget.setY(baseY + animOffset);
    }

    private int removeX() {
        return panelX + panelW - PAD - 20 - (maxScroll() > 0 ? 7 : 0);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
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
        ctx.fill(contentX, py + 26, contentX + Math.round(titleW * eased), py + 27,
                Theme.withAlpha(Theme.ACCENT, eased));
        ctx.drawTextWithShadow(this.textRenderer, this.title, contentX, py + 14, Theme.withAlpha(Theme.TEXT, eased));

        Text status = Text.translatable(cfg.enabled ? "screen.hitboxtweaks.on" : "screen.hitboxtweaks.off");
        int statusX = px + panelW - PAD - 38 - 6 - this.textRenderer.getWidth(status);
        if (statusX > contentX + titleW + 8) {
            ctx.drawTextWithShadow(this.textRenderer, status, statusX, py + 15,
                    Theme.withAlpha(cfg.enabled ? Theme.GREEN : Theme.OFFLINE, eased));
        }

        Theme.panel(ctx, previewX, py + (previewY - panelY), previewW, previewH, 5,
                Theme.withAlpha(0xFF0C0C11, eased), Theme.withAlpha(Theme.FIELD_BORDER, eased));

        int rightX = contentX + previewW + 10;
        int rightW = contentW - previewW - 10;

        Text result = Text.translatable("screen.hitboxtweaks.result",
                String.format("%.2f", BLOCK_W * shownWidth), String.format("%.2f", BLOCK_H * shownHeight));
        ctx.drawTextWithShadow(this.textRenderer, result, rightX, py + (resultY - panelY),
                Theme.withAlpha(Theme.ACCENT, eased));

        Text team = Text.translatable("screen.hitboxtweaks.teammates");
        ctx.drawTextWithShadow(this.textRenderer,
                this.textRenderer.trimToWidth(team.getString(), rightW - 44),
                rightX, py + (teamY - panelY) + 4, Theme.withAlpha(Theme.TEXT_DIM, eased));

        Text ignoreTitle = Text.translatable("screen.hitboxtweaks.ignore_title", cfg.ignoredPlayers.size());
        ctx.drawTextWithShadow(this.textRenderer, ignoreTitle, contentX, py + (ignoreLabelY - panelY),
                Theme.withAlpha(Theme.TEXT_DIM, eased));
        Theme.panel(ctx, contentX, py + (ignoreInputY - panelY), contentW - ignoreAddW - 8, ROW_H, 4,
                Theme.withAlpha(Theme.FIELD, eased),
                Theme.withAlpha(ignoreField != null && ignoreField.isFocused()
                        ? Theme.ACCENT_SOFT : Theme.FIELD_BORDER, eased));

        int creditRowY = py + (creditY - panelY);
        ctx.fill(contentX, creditRowY - 6, px + panelW - PAD, creditRowY - 5, Theme.withAlpha(Theme.DIVIDER, eased));
        Text by = Text.translatable("screen.hitboxtweaks.credits");
        if (this.textRenderer.getWidth(by) < contentW - ICON_H * 2 - 12) {
            ctx.drawTextWithShadow(this.textRenderer, by, contentX, creditRowY + 6,
                    Theme.withAlpha(Theme.TEXT_DIM, eased));
        }
    }

    /**
     * Модель гравця з двома рамками: ванільний хітбокс і поточний.
     * drawEntity малює один блок як `size` пікселів і центрує сутність у переданому
     * прямокутнику — тому прямокутник зсуваємо так, щоб ноги стали рівно на низ рамки.
     */
    private void renderPreview(DrawContext ctx, int mouseX, int mouseY) {
        float eased = Theme.easeOutCubic(openAnim);
        int py = previewY + animOffset;
        int cx = previewX + previewW / 2;
        int areaTop = py + 4;
        int areaBottom = py + previewH - 13;
        int areaH = areaBottom - areaTop;

        // масштаб такий, щоб поточна рамка завжди вміщалась у превью
        float blocksTall = BLOCK_H * Math.max(1.0f, shownHeight) + 0.3f;
        int size = Math.max(6, (int) (areaH / blocksTall));

        float boxH = BLOCK_H * shownHeight * size;
        float feetY = areaTop + (areaH + boxH) / 2.0f;

        AbstractClientPlayerEntity player = this.client == null ? null : this.client.player;
        if (player != null) {
            int shift = Math.round(feetY - FEET_OFFSET * size - (areaTop + areaBottom) / 2.0f);
            ctx.enableScissor(previewX + 1, py + 1, previewX + previewW - 1, py + previewH - 1);
            InventoryScreen.drawEntity(ctx, previewX + 2, areaTop + shift, previewX + previewW - 2,
                    areaBottom + shift, size, 0.0625f, mouseX, mouseY, player);
            ctx.disableScissor();
        } else {
            ctx.drawCenteredTextWithShadow(this.textRenderer,
                    Text.translatable("screen.hitboxtweaks.no_player"), cx, py + previewH / 2 - 4,
                    Theme.withAlpha(Theme.TEXT_DIM, eased));
        }

        drawBox(ctx, cx, Math.round(feetY), Math.round(BLOCK_W * size), Math.round(BLOCK_H * size),
                Theme.withAlpha(0x59FFFFFF, eased));

        float pulse = 0.75f + 0.25f * MathHelper.sin(time * 2.4f);
        drawBox(ctx, cx, Math.round(feetY), Math.round(BLOCK_W * shownWidth * size), Math.round(boxH),
                Theme.withAlpha(Theme.ACCENT, pulse * eased));

        ctx.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal(String.format("×%.2f  /  ×%.2f", shownWidth, shownHeight)),
                cx, py + previewH - 10, Theme.withAlpha(Theme.TEXT_DIM, eased));
    }

    private void drawBox(DrawContext ctx, int centerX, int feetY, int w, int h, int color) {
        int width = Math.max(2, w);
        int height = Math.max(2, h);
        int x1 = centerX - width / 2;
        int x2 = x1 + width;
        int y1 = feetY - height;
        ctx.fill(x1, y1, x2, y1 + 1, color);
        ctx.fill(x1, feetY - 1, x2, feetY, color);
        ctx.fill(x1, y1, x1 + 1, feetY, color);
        ctx.fill(x2 - 1, y1, x2, feetY, color);
    }

    private void renderIgnoreList(DrawContext ctx) {
        HitboxConfig cfg = HitboxConfig.get();
        List<String> names = cfg.ignoredPlayers;
        float eased = Theme.easeOutCubic(openAnim);

        int listT = listTop + animOffset;
        int listB = listBottom + animOffset;
        int rowX = panelX + PAD;
        int rowW = panelW - PAD * 2 - (maxScroll() > 0 ? 7 : 0);

        if (names.isEmpty()) {
            ctx.drawCenteredTextWithShadow(this.textRenderer,
                    Text.translatable("screen.hitboxtweaks.ignore_empty"),
                    panelX + panelW / 2, (listT + listB) / 2 - 4, Theme.withAlpha(0xFF63636E, eased));
            return;
        }

        ctx.enableScissor(panelX + 1, listT, panelX + panelW - 1, listB);
        for (int i = 0; i < names.size(); i++) {
            int rowY = Math.round(listT - scroll + i * LIST_ROW_H);
            if (rowY + LIST_ROW_H < listT || rowY > listB) continue;

            float hover = i < rowHover.length ? rowHover[i] : 0.0f;
            Theme.roundRect(ctx, rowX, rowY + 1, rowW, LIST_ROW_H - 3, 4,
                    Theme.withAlpha(Theme.mix(Theme.ROW, Theme.ROW_HOVER, hover), eased));
            if (hover > 0.01f) {
                Theme.roundRect(ctx, rowX, rowY + 1, 2, LIST_ROW_H - 3, 1,
                        Theme.withAlpha(Theme.ACCENT, hover * eased));
            }

            String shown = this.textRenderer.trimToWidth(names.get(i), Math.max(16, removeX() - rowX - 14));
            ctx.drawTextWithShadow(this.textRenderer, shown, rowX + 8, rowY + 5,
                    Theme.withAlpha(0xFFD5D5DE, eased));

            boolean hoverX = i == hoveredRow && hoveredRemove;
            Theme.roundRect(ctx, removeX(), rowY + 3, 16, LIST_ROW_H - 7, 3,
                    Theme.withAlpha(hoverX ? 0x66F87171 : 0x00000000, eased));
            ctx.drawCenteredTextWithShadow(this.textRenderer, Text.literal("✕"), removeX() + 8, rowY + 6,
                    Theme.withAlpha(hoverX ? 0xFFFFFFFF : Theme.RED, eased));
        }
        ctx.disableScissor();

        int max = maxScroll();
        if (max > 0) {
            int trackX = panelX + panelW - PAD - 4;
            int trackH = listB - listT;
            Theme.roundRect(ctx, trackX, listT, 3, trackH, 1, Theme.withAlpha(0x1AFFFFFF, eased));
            int thumbH = MathHelper.clamp(
                    Math.round(trackH * (float) trackH / (names.size() * LIST_ROW_H)), 14, trackH);
            int thumbY = listT + Math.round((trackH - thumbH) * (scroll / max));
            Theme.roundRect(ctx, trackX, thumbY, 3, thumbH, 1, Theme.withAlpha(Theme.ACCENT, 0.85f * eased));
        }
    }

    // ---------------------------------------------------------------- ввід

    private int maxScroll() {
        int contentH = HitboxConfig.get().ignoredPlayers.size() * LIST_ROW_H;
        return Math.max(0, contentH - (listBottom - listTop));
    }

    private void clampScroll() {
        scrollTarget = MathHelper.clamp(scrollTarget, 0.0f, maxScroll());
        scroll = MathHelper.clamp(scroll, 0.0f, maxScroll());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (maxScroll() > 0 && mouseY >= listTop + animOffset && mouseY <= listBottom + animOffset) {
            scrollTarget = MathHelper.clamp(scrollTarget - (float) vertical * LIST_ROW_H, 0.0f, maxScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && hoveredRow >= 0) {
            HitboxConfig cfg = HitboxConfig.get();
            if (hoveredRow < cfg.ignoredPlayers.size()) {
                String name = cfg.ignoredPlayers.get(hoveredRow);
                if (hoveredRemove) {
                    cfg.removeIgnored(name);
                    rowHover = new float[cfg.ignoredPlayers.size()];
                    clampScroll();
                } else {
                    ignoreField.setText(name);
                    setFocused(ignoreField);
                    ignoreField.setFocused(true);
                }
                click();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if ((keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) && ignoreField.isFocused()) {
            addIgnored();
            click();
            return true;
        }
        if (keyCode != GLFW.GLFW_KEY_ESCAPE && !ignoreField.isFocused()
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
