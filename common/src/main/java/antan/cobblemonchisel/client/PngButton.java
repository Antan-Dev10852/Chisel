package antan.cobblemonchisel.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class PngButton extends AbstractButton {
    private final boolean selected;
    private final ResourceLocation icon;
    private final Runnable action;

    public PngButton(int x, int y, int width, int height, Component text, boolean selected, ResourceLocation icon, Runnable action) {
        super(x, y, width, height, text);
        this.selected = selected;
        this.icon = icon;
        this.action = action;
    }

    static void drawLabel(GuiGraphics graphics, AbstractWidget widget) {
        Font font = Minecraft.getInstance().font;
        String value = widget.getMessage().getString();
        if (font.width(value) > widget.getWidth() - 6) {
            value = font.plainSubstrByWidth(value, widget.getWidth() - 12) + "...";
        }
        int color = widget.active ? 0xFFFFFF : 0x827C79;
        graphics.drawCenteredString(font, value, widget.getX() + widget.getWidth() / 2, widget.getY() + (widget.getHeight() - 8) / 2, color);
    }

    @Override
    public void onPress() {
        action.run();
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        ResourceLocation sprite;
        if (selected) {
            sprite = Sprites.BUTTON_SELECTED;
        } else if (!active) {
            sprite = Sprites.BUTTON_DISABLED;
        } else if (isHoveredOrFocused()) {
            sprite = Sprites.BUTTON_HOVER;
        } else {
            sprite = Sprites.BUTTON;
        }
        graphics.blitSprite(sprite, getX(), getY(), getWidth(), getHeight());
        if (icon == null) {
            drawLabel(graphics, this);
        } else {
            graphics.blitSprite(icon, getX() + (getWidth() - 9) / 2, getY() + (getHeight() - 9) / 2, 9, 9);
        }
    }

    @Override
    public void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
