package antan.cobblemonchisel.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.function.Consumer;
import java.util.function.Function;

public class ValueSlider extends AbstractSliderButton {
    private final float min;
    private final float max;
    private final float step;
    private final Function<Float, Component> label;
    private final Consumer<Float> changed;

    public ValueSlider(int x, int y, int width, int height, float min, float max, float initial, float step, Function<Float, Component> label, Consumer<Float> changed) {
        super(x, y, width, height, Component.empty(), max > min ? Mth.clamp((initial - min) / (max - min), 0f, 1f) : 0.0);
        this.min = min;
        this.max = max;
        this.step = step;
        this.label = label;
        this.changed = changed;
        updateMessage();
    }

    private float current() {
        float raw = min + (max - min) * (float) value;
        return Mth.clamp(Math.round(raw / step) * step, min, max);
    }

    public void show(float number) {
        value = max > min ? Mth.clamp((number - min) / (max - min), 0f, 1f) : 0.0;
        updateMessage();
    }

    @Override
    public void updateMessage() {
        setMessage(label.apply(current()));
    }

    @Override
    public void applyValue() {
        changed.accept(current());
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.blitSprite(active ? Sprites.INSET : Sprites.BUTTON_DISABLED, getX(), getY(), getWidth(), getHeight());
        if (active) {
            var handle = isHoveredOrFocused() ? Sprites.HANDLE_HOVER : Sprites.HANDLE;
            graphics.blitSprite(handle, getX() + (int) (value * (getWidth() - 6)), getY(), 6, getHeight());
        }
        PngButton.drawLabel(graphics, this);
    }
}
