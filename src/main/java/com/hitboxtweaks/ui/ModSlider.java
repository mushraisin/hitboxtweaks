package com.hitboxtweaks.ui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.Consumer;

/**
 * Слайдер у стилі мода: плавна заливка до повзунка, підсвічування при наведенні,
 * повзунок пружно доїжджає до нового значення.
 */
public class ModSlider extends SliderWidget {

    private final float min;
    private final float max;
    private final String labelKey;
    private final Consumer<Float> onChange;

    private float hover;
    private float knob;
    private long lastFrame = System.nanoTime();

    public ModSlider(int x, int y, int width, int height, String labelKey,
                     float min, float max, float value, Consumer<Float> onChange) {
        super(x, y, width, height, Text.empty(), (value - min) / (max - min));
        this.min = min;
        this.max = max;
        this.labelKey = labelKey;
        this.onChange = onChange;
        this.knob = (float) this.value;
        this.updateMessage();
    }

    public float getFloatValue() {
        return min + (max - min) * (float) this.value;
    }

    /** Оновлює позицію без виклику onChange (наприклад, після «Скинути»). */
    public void setFloatValue(float newValue) {
        this.value = (newValue - min) / (max - min);
        this.updateMessage();
    }

    @Override
    protected void updateMessage() {
        this.setMessage(Text.translatable(labelKey, String.format("%.2f", getFloatValue())));
    }

    @Override
    protected void applyValue() {
        onChange.accept(getFloatValue());
    }

    @Override
    public void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastFrame) / 1_000_000_000.0f);
        lastFrame = now;

        boolean active = this.isHovered() || this.isFocused();
        hover = Theme.approach(hover, active ? 1.0f : 0.0f, 13.0f, dt);
        knob = Theme.approach(knob, (float) this.value, 20.0f, dt);

        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();

        Theme.panel(ctx, x, y, w, h, 4,
                Theme.mix(Theme.FIELD, 0xFF16161E, hover),
                Theme.mix(Theme.FIELD_BORDER, Theme.ACCENT_SOFT, hover));

        // заливка до повзунка
        int fillW = Math.round((w - 4) * knob);
        if (fillW > 0) {
            Theme.roundRect(ctx, x + 2, y + 2, fillW, h - 4, 3,
                    Theme.withAlpha(Theme.ACCENT, 0.22f + 0.16f * hover));
        }

        // повзунок
        int knobX = x + 2 + Math.round((w - 4) * knob);
        int knobW = 4;
        Theme.roundRect(ctx, Math.min(knobX, x + w - 2 - knobW), y + 1, knobW, h - 2, 2,
                Theme.mix(Theme.ACCENT, 0xFFFFFFFF, hover * 0.5f));

        MinecraftClient client = MinecraftClient.getInstance();
        ctx.drawCenteredTextWithShadow(client.textRenderer, getMessage(),
                x + w / 2, y + (h - 8) / 2, Theme.mix(Theme.TEXT, 0xFFFFFFFF, hover));
    }
}
