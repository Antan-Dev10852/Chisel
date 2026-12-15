package antan.cobblemonchisel.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.List;
import java.util.function.Consumer;

public class Dropdown {
    public record Option(String value, String label) {
    }

    private static final int ROW = 14;

    private final int x;
    private final int y;
    private final int width;
    private final List<Option> options;
    private final String current;
    private final Consumer<String> chosen;
    private final int rows;
    private int scroll;

    public Dropdown(int x, int anchorY, int width, int screenHeight, List<Option> options, String current, Consumer<String> chosen) {
        this.x = x;
        this.width = width;
        this.options = options;
        this.current = current;
        this.chosen = chosen;
        this.rows = Math.min(Math.min(options.size(), 9), Math.max(1, (screenHeight - 8) / ROW));
        this.y = Math.max(Math.min(anchorY, screenHeight - rows * ROW - 4), 2);
        int index = 0;
        for (int i = 0; i < options.size(); i++) {
            if (options.get(i).value().equals(current)) {
                index = i;
                break;
            }
        }
        this.scroll = Mth.clamp(index - rows / 2, 0, Math.max(0, options.size() - rows));
    }

    private boolean contains(double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + rows * ROW;
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = Minecraft.getInstance().font;
        graphics.pose().pushPose();
        graphics.pose().translate(0f, 0f, 500f);
        graphics.blitSprite(Sprites.PANEL, x - 4, y - 4, width + 8, rows * ROW + 8);
        for (int index = 0; index < rows; index++) {
            Option option = options.get(scroll + index);
            int top = y + index * ROW;
            boolean hovered = mouseX >= x && mouseX < x + width && mouseY >= top && mouseY < top + ROW;
            ResourceLocation sprite = option.value().equals(current) ? Sprites.ROW_SELECTED : hovered ? Sprites.ROW_HOVER : Sprites.ROW;
            graphics.blitSprite(sprite, x, top, width, ROW);
            graphics.drawString(font, font.plainSubstrByWidth(option.label(), width - 8), x + 4, top + 3, 0xFFFFFF, false);
        }
        if (options.size() > rows) {
            int track = rows * ROW;
            int thumb = Math.max(6, track * rows / options.size());
            graphics.blitSprite(Sprites.SCROLL_THUMB, x + width - 3, y + (track - thumb) * scroll / (options.size() - rows), 3, thumb);
        }
        graphics.pose().popPose();
    }

    public boolean click(double mouseX, double mouseY) {
        if (!contains(mouseX, mouseY)) {
            return false;
        }
        int index = scroll + (int) ((mouseY - y) / ROW);
        if (index >= 0 && index < options.size()) {
            chosen.accept(options.get(index).value());
        }
        return true;
    }

    public void scroll(double amount) {
        scroll = Mth.clamp(scroll - (int) Math.signum(amount), 0, Math.max(0, options.size() - rows));
    }
}
