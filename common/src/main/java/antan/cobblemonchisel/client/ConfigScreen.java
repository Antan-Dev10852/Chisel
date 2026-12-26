package antan.cobblemonchisel.client;

import antan.cobblemonchisel.ChiselConfig;
import antan.cobblemonchisel.ConfigSchema;
import antan.cobblemonchisel.Platform;
import antan.cobblemonchisel.network.ConfigUpdatePayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class ConfigScreen extends Screen {
    private static final int ROW_HEIGHT = 22;

    private final boolean editable;
    private final ChiselConfig clientCopy = ChiselConfig.current().copy();
    private final ChiselConfig serverCopy;
    private final List<EditBox> fields = new ArrayList<>();
    private int tab;
    private int scroll;
    private boolean dragging;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;

    public ConfigScreen(String serverJson, boolean editable) {
        super(Component.translatable("config.cobblemonchisel.title"));
        this.editable = editable;
        ChiselConfig parsed = ChiselConfig.parse(serverJson);
        this.serverCopy = parsed == null ? new ChiselConfig() : parsed;
    }

    private Component text(String key) {
        return Component.translatable("config.cobblemonchisel." + key);
    }

    private ConfigSchema.Side side() {
        return tab == 0 ? ConfigSchema.Side.CLIENT : ConfigSchema.Side.SERVER;
    }

    private ChiselConfig config() {
        return tab == 0 ? clientCopy : serverCopy;
    }

    private List<ConfigSchema.Entry> entries() {
        return ConfigSchema.entries(side());
    }

    private int rows() {
        return Math.max(1, (panelHeight - 82) / ROW_HEIGHT);
    }

    private int listTop() {
        return top + 48;
    }

    private int controlX() {
        return left + panelWidth * 52 / 100;
    }

    private int controlWidth() {
        return left + panelWidth - 16 - controlX();
    }

    private boolean enabled(ConfigSchema.Entry entry) {
        return entry.side() == ConfigSchema.Side.CLIENT || editable;
    }

    private String number(ConfigSchema.Entry entry, float value) {
        return entry.kind() == ConfigSchema.Kind.INT ? Integer.toString((int) value) : String.format(Locale.ROOT, "%.2f", value);
    }

    @Override
    public void init() {
        panelWidth = Math.min(width - 4, 420);
        panelHeight = Math.min(height - 4, 280);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        fields.clear();
        int half = (panelWidth - 12) / 2;
        addRenderableWidget(new PngButton(left + 6, top + 24, half, 18, text("tab_client"), tab == 0, null, () -> {
            tab = 0;
            scroll = 0;
            rebuildWidgets();
        }));
        addRenderableWidget(new PngButton(left + 6 + half, top + 24, half, 18, text("tab_server"), tab == 1, null, () -> {
            tab = 1;
            scroll = 0;
            rebuildWidgets();
        }));
        List<ConfigSchema.Entry> list = entries();
        int rows = rows();
        scroll = Mth.clamp(scroll, 0, Math.max(0, list.size() - rows));
        for (int index = 0; index < rows; index++) {
            int at = scroll + index;
            if (at >= list.size()) {
                break;
            }
            addControl(list.get(at), controlX(), listTop() + index * ROW_HEIGHT + 1, controlWidth(), 18);
        }
        int third = (panelWidth - 12) / 3;
        int y = top + panelHeight - 24;
        addRenderableWidget(new PngButton(left + 6, y, third - 2, 18, text("cancel"), false, null, this::onClose));
        PngButton defaults = new PngButton(left + 6 + third, y, third - 2, 18, text("defaults"), false, null, () -> {
            ChiselConfig fresh = new ChiselConfig();
            entries().forEach(entry -> ConfigSchema.copy(fresh, config(), entry.name()));
            rebuildWidgets();
        });
        defaults.active = side() == ConfigSchema.Side.CLIENT || editable;
        addRenderableWidget(defaults);
        addRenderableWidget(new PngButton(left + 6 + third * 2, y, panelWidth - 12 - third * 2, 18, text("save"), false, null, this::save));
    }

    private void addControl(ConfigSchema.Entry entry, int x, int y, int w, int h) {
        ChiselConfig config = config();
        boolean on = enabled(entry);
        switch (entry.kind()) {
            case BOOL -> {
                boolean value = (Boolean) ConfigSchema.get(config, entry.name());
                PngButton button = new PngButton(x, y, w, h, text(value ? "on" : "off"), value, null, () -> {
                    ConfigSchema.set(config, entry.name(), !value);
                    rebuildWidgets();
                });
                button.active = on;
                addRenderableWidget(button);
            }
            case INT, FLOAT -> {
                float value = Mth.clamp(((Number) ConfigSchema.get(config, entry.name())).floatValue(), entry.min(), entry.max());
                ValueSlider slider = new ValueSlider(x, y, w, h, entry.min(), entry.max(), value, entry.step(), shown -> Component.literal(number(entry, shown)), changed -> {
                    Object stored = entry.kind() == ConfigSchema.Kind.INT ? (Object) Integer.valueOf(changed.intValue()) : (Object) changed;
                    ConfigSchema.set(config, entry.name(), stored);
                });
                slider.active = on;
                addRenderableWidget(slider);
            }
            case CHOICE -> {
                String value = (String) ConfigSchema.get(config, entry.name());
                List<String> choices = entry.choices();
                PngButton button = new PngButton(x, y, w, h, Component.literal(value), false, null, () -> {
                    ConfigSchema.set(config, entry.name(), choices.get((choices.indexOf(value) + 1) % choices.size()));
                    rebuildWidgets();
                });
                button.active = on;
                addRenderableWidget(button);
            }
            case TEXT -> {
                EditBox widget = new EditBox(font, x + 4, y + 4, w - 8, 10, Component.empty());
                widget.setBordered(false);
                widget.setMaxLength(200);
                widget.setValue((String) ConfigSchema.get(config, entry.name()));
                widget.setResponder(typed -> ConfigSchema.set(config, entry.name(), typed.trim()));
                widget.setEditable(on);
                fields.add(widget);
                addRenderableWidget(widget);
            }
            case LIST -> {
                EditBox widget = new EditBox(font, x + 4, y + 4, w - 8, 10, Component.empty());
                widget.setBordered(false);
                widget.setMaxLength(4000);
                @SuppressWarnings("unchecked")
                List<String> current = (List<String>) ConfigSchema.get(config, entry.name());
                widget.setValue(String.join(", ", current));
                widget.setResponder(typed -> {
                    List<String> parsed = new ArrayList<>();
                    Arrays.stream(typed.split(",")).map(String::trim).filter(part -> !part.isEmpty()).forEach(parsed::add);
                    ConfigSchema.set(config, entry.name(), parsed);
                });
                widget.setEditable(on);
                fields.add(widget);
                addRenderableWidget(widget);
            }
        }
    }

    private void save() {
        ChiselConfig.applyFrom(clientCopy, ConfigSchema.clientNames());
        if (editable) {
            Platform.get().sendToServer(new ConfigUpdatePayload(ChiselConfig.toJson(serverCopy)));
        }
        onClose();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderBackground(graphics, mouseX, mouseY, delta);
        graphics.blitSprite(Sprites.PANEL, left, top, panelWidth, panelHeight);
        graphics.blitSprite(Sprites.TITLE, left + 3, top + 3, panelWidth - 6, 16);
        List<ConfigSchema.Entry> list = entries();
        int rows = rows();
        for (int index = 0; index < rows; index++) {
            if (scroll + index >= list.size()) {
                break;
            }
            graphics.blitSprite(Sprites.ROW, left + 6, listTop() + index * ROW_HEIGHT, panelWidth - 24, ROW_HEIGHT - 1);
        }
        for (EditBox box : fields) {
            graphics.blitSprite(box.isFocused() ? Sprites.FIELD_FOCUSED : Sprites.FIELD, box.getX() - 4, box.getY() - 4, box.getWidth() + 8, 16);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, left + panelWidth / 2, top + 7, 0xF0E8E4);
        List<ConfigSchema.Entry> list = entries();
        int rows = rows();
        int labelWidth = controlX() - left - 18;
        for (int index = 0; index < rows; index++) {
            int at = scroll + index;
            if (at >= list.size()) {
                break;
            }
            ConfigSchema.Entry entry = list.get(at);
            String label = Component.translatable("config.cobblemonchisel." + entry.name()).getString();
            if (entry.restart()) {
                label += " *";
            }
            int color = enabled(entry) ? 0xFFFFFF : 0x827C79;
            graphics.drawString(font, font.plainSubstrByWidth(label, labelWidth), left + 12, listTop() + index * ROW_HEIGHT + 7, color, false);
        }
        if (list.size() > rows) {
            int track = rows * ROW_HEIGHT;
            int thumb = Math.max(8, track * rows / list.size());
            int offset = (track - thumb) * scroll / (list.size() - rows);
            graphics.blitSprite(Sprites.SCROLL_TRACK, left + panelWidth - 12, listTop(), 6, track);
            graphics.blitSprite(Sprites.SCROLL_THUMB, left + panelWidth - 12, listTop() + offset, 6, thumb);
        }
        int noteY = top + panelHeight - 36;
        if (tab == 1 && !editable) {
            graphics.drawString(font, text("no_permission"), left + 8, noteY, 0xFF7A6E, false);
        } else {
            graphics.drawString(font, text("restart_note"), left + 8, noteY, 0xA29B97, false);
        }
    }

    private void scrollTo(double mouseY) {
        List<ConfigSchema.Entry> list = entries();
        double fraction = Mth.clamp((mouseY - listTop()) / (rows() * ROW_HEIGHT), 0.0, 1.0);
        scroll = (int) Math.round(fraction * Math.max(0, list.size() - rows()));
        rebuildWidgets();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int trackX = left + panelWidth - 12;
        if (button == 0 && mouseX >= trackX - 2 && mouseX <= trackX + 8 && mouseY >= listTop() && mouseY < listTop() + rows() * ROW_HEIGHT) {
            dragging = true;
            scrollTo(mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (dragging) {
            scrollTo(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scroll -= (int) Math.signum(verticalAmount);
        rebuildWidgets();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
