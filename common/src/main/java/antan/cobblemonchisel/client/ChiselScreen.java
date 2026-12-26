package antan.cobblemonchisel.client;

import antan.cobblemonchisel.ChiselConfig;
import antan.cobblemonchisel.Platform;
import antan.cobblemonchisel.StatueData;
import antan.cobblemonchisel.client.SpeciesCatalog.CatalogEntry;
import antan.cobblemonchisel.client.SpeciesCatalog.FormChoice;
import antan.cobblemonchisel.network.ConfirmPayload;
import antan.cobblemonchisel.network.Limits;
import antan.cobblemonchisel.network.PartyEntry;
import antan.cobblemonchisel.network.RequestConfigPayload;
import com.cobblemon.mod.common.client.render.models.blockbench.FloatingState;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

public class ChiselScreen extends Screen {
    private record Header(Component text, int x, int y) {
    }

    private static final int ROW_HEIGHT = 22;

    private final BlockPos pos;
    private final Limits limits;
    private final List<CatalogEntry> catalog;
    private List<CatalogEntry> filtered = List.of();
    private StatueData data;
    private String search = "";
    private int mode;
    private boolean alphabetical;
    private String typeFilter = "";
    private String generationFilter = "";
    private int tab;
    private final List<PartyEntry> party;
    private int scroll;
    private int formIndex;
    private int variantIndex;
    private String gender = "";
    private boolean shiny;
    private String extra = "";
    private float previewTurn;
    private float zoom = 1f;
    private FloatingState previewState = new FloatingState();
    private final Map<String, FloatingState> iconStates = new HashMap<>();
    private final long openedAt = Util.getMillis();
    private boolean draggingScroll;
    private boolean draggingPreview;
    private Dropdown dropdown;
    private final List<EditBox> fields = new ArrayList<>();
    private final List<Header> headers = new ArrayList<>();

    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private int listWidth = 128;
    private int sideWidth = 132;

    public ChiselScreen(BlockPos pos, StatueData initial, Limits limits, List<PartyEntry> party) {
        super(Component.translatable("screen.cobblemonchisel.title"));
        this.pos = pos;
        this.limits = limits;
        this.party = party;
        this.catalog = SpeciesCatalog.entries(limits.blacklist());
        this.data = initial;
        this.shiny = initial.aspects().contains("shiny");
        CatalogEntry entry = catalog.stream().filter(candidate -> candidate.id().equals(initial.species())).findFirst()
            .orElseGet(() -> catalog.stream().min(Comparator.comparingInt(CatalogEntry::dex)).orElse(null));
        if (entry != null && !entry.id().equals(initial.species())) {
            data = data.withSpecies(entry.id());
        }
        if (entry != null) {
            restore(entry, initial.aspects());
        }
        refilter();
    }

    private void restore(CatalogEntry entry, List<String> aspects) {
        List<String> remaining = new ArrayList<>(aspects);
        remaining.remove("shiny");
        gender = remaining.contains("male") ? "male" : remaining.contains("female") ? "female" : "";
        remaining.remove(gender);
        List<FormChoice> forms = SpeciesCatalog.forms(entry.species());
        formIndex = 0;
        for (int index = forms.size() - 1; index >= 0; index--) {
            List<String> formAspects = forms.get(index).aspects();
            if (!formAspects.isEmpty() && remaining.containsAll(formAspects)) {
                formIndex = index;
                break;
            }
        }
        remaining.removeAll(Set.copyOf(forms.get(formIndex).aspects()));
        List<String> variants = SpeciesCatalog.variants(entry.species());
        variantIndex = 0;
        for (int index = 0; index < variants.size(); index++) {
            if (!variants.get(index).isEmpty() && remaining.contains(variants.get(index))) {
                variantIndex = index;
                break;
            }
        }
        remaining.remove(variants.get(variantIndex));
        extra = String.join(" ", remaining);
    }

    private CatalogEntry selected() {
        return catalog.stream().filter(entry -> entry.id().equals(data.species())).findFirst().orElse(null);
    }

    private void rebuildAspects() {
        CatalogEntry entry = selected();
        if (entry == null) {
            return;
        }
        Set<String> aspects = new LinkedHashSet<>();
        List<FormChoice> forms = SpeciesCatalog.forms(entry.species());
        if (formIndex >= 0 && formIndex < forms.size()) {
            aspects.addAll(forms.get(formIndex).aspects());
        }
        List<String> variants = SpeciesCatalog.variants(entry.species());
        if (variantIndex >= 0 && variantIndex < variants.size() && !variants.get(variantIndex).isEmpty()) {
            aspects.add(variants.get(variantIndex));
        }
        if (!gender.isEmpty()) {
            aspects.add(gender);
        }
        if (shiny) {
            aspects.add("shiny");
        }
        for (String part : extra.split("[ ,]")) {
            if (!part.isBlank()) {
                aspects.add(part);
            }
        }
        data = data.withAspects(new ArrayList<>(aspects));
        previewState = new FloatingState();
    }

    private void refilter() {
        String query = search.trim().toLowerCase(Locale.ROOT);
        String dexQuery = query.startsWith("#") ? query.substring(1) : query;
        List<CatalogEntry> matches = new ArrayList<>();
        for (CatalogEntry entry : catalog) {
            boolean textMatch = query.isEmpty() || entry.name().toLowerCase(Locale.ROOT).contains(query) || entry.id().contains(query) || Integer.toString(entry.dex()).equals(dexQuery);
            boolean typeMatch = typeFilter.isEmpty() || entry.types().contains(typeFilter);
            boolean generationMatch = generationFilter.isEmpty() || entry.generation().equals(generationFilter);
            boolean favoriteMatch = mode != 1 || ClientPrefs.data().favorites.contains(entry.id());
            boolean recentMatch = mode != 2 || ClientPrefs.data().recent.contains(entry.id());
            if (textMatch && typeMatch && generationMatch && favoriteMatch && recentMatch) {
                matches.add(entry);
            }
        }
        if (mode == 2) {
            matches.sort(Comparator.comparingInt(entry -> ClientPrefs.data().recent.indexOf(entry.id())));
        } else if (alphabetical) {
            matches.sort(Comparator.comparing(entry -> entry.name().toLowerCase(Locale.ROOT)));
        } else {
            matches.sort(Comparator.comparingInt(CatalogEntry::dex).thenComparing(CatalogEntry::id));
        }
        filtered = matches;
        scroll = 0;
    }

    private Component text(String key, Object... args) {
        return Component.translatable("screen.cobblemonchisel." + key, args);
    }

    private String shorten(String value, int width) {
        return font.width(value) <= width ? value : font.plainSubstrByWidth(value, Math.max(0, width - 8)) + "...";
    }

    private static String pretty(String value) {
        String spaced = value.replace('_', ' ');
        return spaced.isEmpty() ? spaced : Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }

    private PngButton button(int x, int y, int width, int height, Component label, String tip, boolean selectedState, String icon, Runnable action) {
        PngButton widget = new PngButton(x, y, width, height, label, selectedState, icon == null ? null : Sprites.of(icon), action);
        if (tip != null) {
            widget.setTooltip(Tooltip.create(text("tip_" + tip)));
        }
        return addRenderableWidget(widget);
    }

    private EditBox field(int x, int y, int width, Component hint, String value, Consumer<String> changed) {
        EditBox widget = new EditBox(font, x + 4, y + 4, width - 8, 10, hint);
        widget.setBordered(false);
        widget.setMaxLength(200);
        widget.setHint(hint);
        widget.setValue(value);
        widget.setResponder(changed);
        fields.add(widget);
        return addRenderableWidget(widget);
    }

    private PngButton select(int x, int y, int width, int buttonHeight, Component label, List<Dropdown.Option> options, String current, Consumer<String> chosen) {
        return button(x, y, width, buttonHeight, label, null, false, null, () -> {
            dropdown = new Dropdown(x, y + buttonHeight, width, this.height, options, current, value -> {
                chosen.accept(value);
                dropdown = null;
                rebuildWidgets();
            });
        });
    }

    @Override
    public void init() {
        panelWidth = Math.min(width - 4, 560);
        panelHeight = Math.min(height - 4, 300);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        listWidth = panelWidth >= 480 ? 156 : panelWidth >= 400 ? 128 : 110;
        sideWidth = panelWidth >= 480 ? 160 : panelWidth >= 400 ? 132 : 118;
        fields.clear();
        headers.clear();
        initList();

        int sideX = left + panelWidth - sideWidth - 6;
        String[] tabs = {"tab_look", "tab_transform", "tab_extra"};
        int share = sideWidth / 3;
        for (int index = 0; index < tabs.length; index++) {
            int chosen = index;
            button(sideX + share * index, top + 3, index == 2 ? sideWidth - share * 2 : share, 15, text(tabs[index]), null, tab == index, null, () -> {
                tab = chosen;
                rebuildWidgets();
            });
        }
        if (tab == 1) {
            initTransform(sideX, top + 22);
        } else if (tab == 2) {
            initExtra(sideX, top + 22);
        } else {
            initLook(sideX, top + 22);
        }

        int half = sideWidth / 2;
        button(sideX, top + panelHeight - 24, half - 2, 18, text("cancel"), null, false, null, this::onClose);
        button(sideX + half + 2, top + panelHeight - 24, half - 2, 18, text(pos == null ? "create" : "save"), null, false, null, this::confirm).active = selected() != null;

        button(left + listWidth - 7, top + 4, 14, 14, text("settings"), "settings", false, "gear", () -> Platform.get().sendToServer(RequestConfigPayload.INSTANCE));
        button(previewRight() - 20, top + 26, 16, 16, text("shiny"), "shiny", shiny, shiny ? "shiny_on" : "shiny_off", () -> {
            shiny = !shiny;
            rebuildAspects();
            rebuildWidgets();
        });
        button(previewRight() - 20, top + 44, 16, 16, text("reset_view"), "reset_view", false, "reset", () -> {
            previewTurn = 0f;
            zoom = 1f;
        });
    }

    private void initList() {
        int x = left + 6;
        field(x, top + 22, listWidth, text("search"), search, value -> {
            search = value;
            refilter();
        });
        int third = listWidth / 3;
        String[] keys = {"all", "favorites", "recent"};
        for (int index = 0; index < keys.length; index++) {
            int modeIndex = index;
            button(x + third * index, top + 40, index == 2 ? listWidth - third * 2 : third, 16, text(keys[index]), null, mode == index, null, () -> {
                mode = modeIndex;
                refilter();
                rebuildWidgets();
            });
        }
        button(x, top + 58, 18, 16, text("sort_dex"), "sort", false, alphabetical ? "sort_name" : "sort_dex", () -> {
            alphabetical = !alphabetical;
            refilter();
            rebuildWidgets();
        });
        int half = (listWidth - 18) / 2;
        List<Dropdown.Option> types = new ArrayList<>();
        types.add(new Dropdown.Option("", text("any_type").getString()));
        catalog.stream().flatMap(entry -> entry.types().stream()).distinct().sorted().forEach(type -> types.add(new Dropdown.Option(type, pretty(type))));
        select(x + 18, top + 58, half, 16, typeFilter.isEmpty() ? text("type") : Component.literal(shorten(pretty(typeFilter), half - 4)), types, typeFilter, value -> {
            typeFilter = value;
            refilter();
        });
        List<Dropdown.Option> generations = new ArrayList<>();
        generations.add(new Dropdown.Option("", text("any_generation").getString()));
        catalog.stream().map(CatalogEntry::generation).filter(value -> !value.isEmpty()).distinct()
            .sorted(Comparator.comparingInt(ChiselScreen::generationNumber))
            .forEach(value -> generations.add(new Dropdown.Option(value, pretty(value))));
        int rest = listWidth - 18 - half;
        select(x + 18 + half, top + 58, rest, 16, generationFilter.isEmpty() ? text("generation") : Component.literal(pretty(generationFilter)), generations, generationFilter, value -> {
            generationFilter = value;
            refilter();
        });
    }

    private static int generationNumber(String value) {
        String digits = value.replaceFirst("^gen", "");
        int end = 0;
        while (end < digits.length() && Character.isDigit(digits.charAt(end))) {
            end++;
        }
        return end == 0 ? 0 : Integer.parseInt(digits.substring(0, end));
    }

    private int step(int sections) {
        return Mth.clamp((panelHeight - 50 - sections * 11) / 7, 15, 22);
    }

    private int header(String key, int x, int y) {
        headers.add(new Header(text(key), x, y + 1));
        return y + 11;
    }

    private void initLook(int x, int start) {
        CatalogEntry entry = selected();
        if (entry == null) {
            return;
        }
        int step = step(2);
        int h = Math.min(step - 2, 18);
        int y = header("section_appearance", x, start);
        List<FormChoice> forms = SpeciesCatalog.forms(entry.species());
        String formName = formIndex >= 0 && formIndex < forms.size() ? forms.get(formIndex).name() : "Normal";
        List<Dropdown.Option> formOptions = new ArrayList<>();
        for (int index = 0; index < forms.size(); index++) {
            formOptions.add(new Dropdown.Option(Integer.toString(index), forms.get(index).name()));
        }
        select(x, y, sideWidth, h, text("form", shorten(formName, sideWidth - 40)), formOptions, Integer.toString(formIndex), value -> {
            formIndex = Integer.parseInt(value);
            rebuildAspects();
        }).active = forms.size() > 1;
        y += step;
        List<String> variants = SpeciesCatalog.variants(entry.species());
        String variant = variantIndex >= 0 && variantIndex < variants.size() ? variants.get(variantIndex) : "";
        List<Dropdown.Option> variantOptions = new ArrayList<>();
        for (int index = 0; index < variants.size(); index++) {
            variantOptions.add(new Dropdown.Option(Integer.toString(index), variants.get(index).isEmpty() ? "-" : variants.get(index)));
        }
        select(x, y, sideWidth, h, text("variant", shorten(variant.isEmpty() ? "-" : variant, sideWidth - 50)), variantOptions, Integer.toString(variantIndex), value -> {
            variantIndex = Integer.parseInt(value);
            rebuildAspects();
        }).active = variants.size() > 1;
        y += step;
        int third = sideWidth / 3;
        String[][] genders = {{"", "genderless"}, {"male", "male"}, {"female", "female"}};
        for (int index = 0; index < genders.length; index++) {
            String value = genders[index][0];
            String icon = genders[index][1];
            button(x + third * index, y, index == 2 ? sideWidth - third * 2 : third, h, text("gender_" + icon), "gender_" + icon, gender.equals(value), icon, () -> {
                gender = value;
                rebuildAspects();
                rebuildWidgets();
            });
        }
        y += step;
        field(x, y, sideWidth, text("aspects"), extra, value -> {
            extra = value;
            rebuildAspects();
        });
        y = header("section_animation", x, y + step);
        List<Dropdown.Option> poses = new ArrayList<>();
        poses.add(new Dropdown.Option("", text("auto").getString()));
        StatueModelRenderer.poses(data).forEach(name -> poses.add(new Dropdown.Option(name, name)));
        String poseLabel = data.pose().isEmpty() ? text("auto").getString() : data.pose();
        select(x, y, sideWidth, h, text("pose", shorten(poseLabel, sideWidth - 40)), poses, data.pose(), value -> {
            data = data.withPose(value);
            previewState = new FloatingState();
        });
        y += step;
        button(x, y, 20, h, text(data.frozen() ? "frozen" : "animated"), "freeze", false, data.frozen() ? "pause" : "play", () -> {
            data = data.withFrozen(!data.frozen());
            rebuildWidgets();
        });
        ValueSlider frame = new ValueSlider(x + 22, y, sideWidth - 22, h, 0f, (float) limits.maxFrame(), data.frame(), 1f, value -> text("frame", value.intValue()), value -> data = data.withFrame(value));
        frame.active = data.frozen();
        addRenderableWidget(frame);
    }

    private void numberRow(int x, int y, int h, String key, float min, float max, float value, float step, Function<Float, String> format, Consumer<Float> apply) {
        boolean[] syncing = {false};
        EditBox[] input = {null};
        ValueSlider slider = addRenderableWidget(new ValueSlider(x, y, sideWidth - 44, h, min, max, value, step, shown -> text(key, format.apply(shown)), changed -> {
            apply.accept(changed);
            syncing[0] = true;
            if (input[0] != null) {
                input[0].setValue(format.apply(changed));
            }
            syncing[0] = false;
        }));
        input[0] = field(x + sideWidth - 42, y + (h - 16) / 2, 42, Component.empty(), format.apply(value), typed -> {
            Float number = parse(typed);
            if (!syncing[0] && number != null && Float.isFinite(number) && number >= min && number <= max) {
                apply.accept(number);
                slider.show(number);
            }
        });
    }

    private static Float parse(String typed) {
        try {
            return Float.valueOf(typed.replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String decimal(float value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private void initTransform(int x, int start) {
        int step = step(3);
        int h = Math.min(step - 2, 18);
        int y = header("section_size", x, start);
        numberRow(x, y, h, "scale", limits.minScale(), limits.maxScale(), data.scale(), 0.05f, ChiselScreen::decimal, value -> data = data.withScale(value));
        y += step;
        numberRow(x, y, h, "rotation", 0f, 359f, data.yaw(), 1f, value -> Integer.toString(value.intValue()), value -> data = data.withYaw(value));
        y = header("section_offset", x, y + step);
        addRenderableWidget(new ValueSlider(x, y, sideWidth, h, -limits.horizontal(), limits.horizontal(), data.offsetX(), 0.05f, value -> text("offset_x", decimal(value)), value -> data = data.withOffsetX(value)));
        y += step;
        addRenderableWidget(new ValueSlider(x, y, sideWidth, h, limits.minVertical(), limits.maxVertical(), data.offsetY(), 0.05f, value -> text("offset_y", decimal(value)), value -> data = data.withOffsetY(value)));
        y += step;
        addRenderableWidget(new ValueSlider(x, y, sideWidth, h, -limits.horizontal(), limits.horizontal(), data.offsetZ(), 0.05f, value -> text("offset_z", decimal(value)), value -> data = data.withOffsetZ(value)));
        y = header("section_pedestal", x, y + step);
        List<Dropdown.Option> pedestals = new ArrayList<>();
        pedestals.add(new Dropdown.Option("", text("none").getString()));
        for (String id : limits.pedestals()) {
            ResourceLocation parsed = ResourceLocation.tryParse(id);
            if (parsed != null) {
                pedestals.add(new Dropdown.Option(id, BuiltInRegistries.BLOCK.get(parsed).getName().getString()));
            }
        }
        String current = pedestals.stream().filter(option -> option.value().equals(data.pedestal())).map(Dropdown.Option::label).findFirst().orElse(text("none").getString());
        select(x, y, sideWidth, h, Component.literal(shorten(current, sideWidth - 8)), pedestals, data.pedestal(), value -> data = data.withPedestal(value));
        y += step;
        button(x, y, sideWidth, h, text("reset"), null, false, null, () -> {
            data = data.withScale(Mth.clamp(1f, limits.minScale(), limits.maxScale())).withYaw(0f).withOffsetX(0f).withOffsetY(0f).withOffsetZ(0f).withPedestal("");
            rebuildWidgets();
        });
    }

    private void initExtra(int x, int start) {
        int step = step(3);
        int h = Math.min(step - 2, 18);
        int y = header("section_tilt", x, start);
        addRenderableWidget(new ValueSlider(x, y, sideWidth, h, -180f, 180f, data.pitch(), 5f, value -> text("pitch", value.intValue()), value -> data = data.withPitch(value)));
        y += step;
        addRenderableWidget(new ValueSlider(x, y, sideWidth, h, -180f, 180f, data.roll(), 5f, value -> text("roll", value.intValue()), value -> data = data.withRoll(value)));
        y = header("section_finish", x, y + step);
        List<Dropdown.Option> materials = new ArrayList<>();
        StatueData.MATERIALS.forEach(value -> materials.add(new Dropdown.Option(value, text("material_" + (value.isEmpty() ? "none" : value)).getString())));
        select(x, y, sideWidth, h, text("material_" + (data.material().isEmpty() ? "none" : data.material())), materials, data.material(), value -> data = data.withMaterial(value));
        y += step;
        field(x, y, sideWidth, text("plaque"), data.plaque(), value -> data = data.withPlaque(value)).setMaxLength(48);
        y = header("section_interact", x, y + step);
        List<Dropdown.Option> actions = new ArrayList<>();
        StatueData.ACTIONS.forEach(value -> actions.add(new Dropdown.Option(value, text("action_" + (value.isEmpty() ? "none" : value)).getString())));
        select(x, y, sideWidth, h, text("action_" + (data.action().isEmpty() ? "none" : data.action())), actions, data.action(), value -> data = data.withAction(value));
        y += step;
        List<Dropdown.Option> members = new ArrayList<>();
        for (int index = 0; index < party.size(); index++) {
            String id = party.get(index).species();
            String name = catalog.stream().filter(entry -> entry.id().equals(id)).map(CatalogEntry::name).findFirst().orElse(id);
            members.add(new Dropdown.Option(Integer.toString(index), name));
        }
        select(x, y, sideWidth, h, text("party"), members, "", value -> importMember(party.get(Integer.parseInt(value)))).active = !members.isEmpty();
    }

    private void importMember(PartyEntry member) {
        CatalogEntry entry = catalog.stream().filter(candidate -> candidate.id().equals(member.species())).findFirst().orElse(null);
        if (entry == null) {
            return;
        }
        data = data.withSpecies(entry.id()).withPose("").withFrame(0f);
        shiny = member.aspects().contains("shiny");
        restore(entry, member.aspects());
        rebuildAspects();
    }

    private void confirm() {
        if (selected() == null) {
            return;
        }
        ClientPrefs.remember(data.species());
        Platform.get().sendToServer(new ConfirmPayload(pos, data));
        onClose();
    }

    private void choose(CatalogEntry entry) {
        data = data.withSpecies(entry.id()).withPose("").withFrame(0f);
        formIndex = 0;
        variantIndex = 0;
        gender = "";
        extra = "";
        rebuildAspects();
        rebuildWidgets();
    }

    private void click() {
        if (minecraft != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
        }
    }

    private int listTop() {
        return top + 78;
    }

    private int visibleRows() {
        return Math.max(1, (panelHeight - 84) / ROW_HEIGHT);
    }

    private int previewLeft() {
        return left + listWidth + 12;
    }

    private int previewRight() {
        return left + panelWidth - sideWidth - 12;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderBackground(graphics, mouseX, mouseY, delta);
        graphics.blitSprite(Sprites.PANEL, left, top, panelWidth, panelHeight);
        graphics.blitSprite(Sprites.TITLE, left + 3, top + 3, listWidth + 6, 16);
        graphics.blitSprite(Sprites.INSET, left + 4, listTop() - 2, listWidth + 4, visibleRows() * ROW_HEIGHT + 4);
        int width = previewRight() - previewLeft();
        graphics.blitSprite(Sprites.PREVIEW, previewLeft(), top + 6, width, panelHeight - 12);
        graphics.blitSprite(Sprites.GRID, previewLeft() + 2, top + 8, width - 4, panelHeight - 16);
        int disc = Math.min(96, width - 12);
        graphics.blitSprite(Sprites.DISC, previewLeft() + (width - disc) / 2, top + panelHeight - 48, disc, 24);
        for (EditBox box : fields) {
            graphics.blitSprite(box.isFocused() ? Sprites.FIELD_FOCUSED : Sprites.FIELD, box.getX() - 4, box.getY() - 4, box.getWidth() + 8, 16);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        Dropdown open = dropdown;
        int x = open == null ? mouseX : -1000;
        int y = open == null ? mouseY : -1000;
        super.render(graphics, x, y, delta);
        graphics.drawCenteredString(font, title, left + 6 + listWidth / 2, top + 7, 0xF0E8E4);
        for (Header header : headers) {
            graphics.drawString(font, header.text(), header.x(), header.y(), 0xFFFF7A6E, true);
        }
        float time = (Util.getMillis() - openedAt) / 50f;
        drawList(graphics, x, y);
        drawPreview(graphics, time);
        if (open != null) {
            open.render(graphics, mouseX, mouseY);
        }
    }

    private void drawList(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = left + 6;
        if (filtered.isEmpty()) {
            graphics.drawString(font, text("empty"), x + 4, listTop() + 6, 0xA0A0A0, false);
            return;
        }
        int rows = visibleRows();
        boolean icons = ChiselConfig.current().listIcons;
        for (int row = 0; row < rows; row++) {
            int at = scroll + row;
            if (at >= filtered.size()) {
                break;
            }
            CatalogEntry entry = filtered.get(at);
            int y = listTop() + row * ROW_HEIGHT;
            boolean hovered = mouseX >= x && mouseX < x + listWidth && mouseY >= y && mouseY < y + ROW_HEIGHT;
            ResourceLocation sprite = entry.id().equals(data.species()) ? Sprites.ROW_SELECTED : hovered ? Sprites.ROW_HOVER : Sprites.ROW;
            graphics.blitSprite(sprite, x, y, listWidth - 6, ROW_HEIGHT - 1);
            if (icons) {
                graphics.enableScissor(x + 1, y + 1, x + 22, y + ROW_HEIGHT - 2);
                StatueData icon = StatueData.DEFAULT.withSpecies(entry.id());
                StatueModelRenderer.draw(graphics, icon, iconStates.computeIfAbsent(entry.id(), key -> new FloatingState()), 0f, x + 11f, y + 19f, 17f, 25f, 10f);
                graphics.disableScissor();
            }
            int textX = icons ? x + 25 : x + 4;
            int space = x + listWidth - 20 - textX;
            graphics.drawString(font, shorten(entry.name(), space), textX, y + 2, 0xFFFFFF, false);
            graphics.drawString(font, String.format(Locale.ROOT, "#%04d", entry.dex()), textX, y + 12, 0xC8C1BD, false);
            String star = ClientPrefs.data().favorites.contains(entry.id()) ? "star" : "star_off";
            graphics.blitSprite(Sprites.of(star), x + listWidth - 18, y + 6, 9, 9);
        }
        if (filtered.size() > rows) {
            int track = rows * ROW_HEIGHT;
            int thumb = Math.max(8, track * rows / filtered.size());
            int offset = (track - thumb) * scroll / (filtered.size() - rows);
            graphics.blitSprite(Sprites.SCROLL_TRACK, x + listWidth - 5, listTop(), 6, track);
            graphics.blitSprite(Sprites.SCROLL_THUMB, x + listWidth - 5, listTop() + offset, 6, thumb);
        }
    }

    private void drawPreview(GuiGraphics graphics, float time) {
        CatalogEntry entry = selected();
        if (entry == null) {
            return;
        }
        int x1 = previewLeft();
        int x2 = previewRight();
        int center = (x1 + x2) / 2;
        graphics.drawCenteredString(font, shorten(entry.name(), x2 - x1 - 6), center, top + 12, 0xFFFFFF);
        int badge = Math.min(52, (x2 - x1 - 30) / 2);
        int badgeX = center - (entry.types().size() * (badge + 2) - 2) / 2;
        for (String type : entry.types()) {
            graphics.blitSprite(Sprites.type(type), badgeX, top + 23, badge, 12);
            graphics.drawCenteredString(font, shorten(pretty(type), badge - 2), badgeX + badge / 2, top + 25, 0xFFFFFF);
            badgeX += badge + 2;
        }
        graphics.enableScissor(x1 + 2, top + 37, x2 - 2, top + panelHeight - 20);
        float size = Math.min((x2 - x1) * 0.7f, (panelHeight - 90) * 0.85f) * zoom;
        float ticks = data.frozen() ? data.frame() : time * ChiselConfig.current().animationSpeed;
        StatueModelRenderer.draw(graphics, data, previewState, ticks, (float) center, top + panelHeight - 36f, size, data.yaw() + previewTurn, 10f);
        graphics.disableScissor();
        graphics.drawCenteredString(font, shorten(text("drag").getString(), x2 - x1 - 4), center, top + panelHeight - 17, 0xA29B97);
    }

    private boolean inPreview(double mouseX, double mouseY) {
        return mouseX > previewLeft() && mouseX < previewRight() && mouseY > top + 6 && mouseY < top + panelHeight - 6;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (dropdown != null) {
            if (dropdown.click(mouseX, mouseY)) {
                click();
            } else {
                dropdown = null;
            }
            return true;
        }
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button != 0) {
            return false;
        }
        int x = left + 6;
        boolean inRows = mouseY >= listTop() && mouseY < listTop() + visibleRows() * ROW_HEIGHT;
        if (inRows && mouseX >= x + listWidth - 6 && mouseX <= x + listWidth + 2) {
            draggingScroll = true;
            scrollTo(mouseY);
            return true;
        }
        if (inRows && mouseX >= x && mouseX < x + listWidth - 6) {
            int at = scroll + (int) ((mouseY - listTop()) / ROW_HEIGHT);
            if (at < 0 || at >= filtered.size()) {
                return false;
            }
            CatalogEntry entry = filtered.get(at);
            click();
            if (mouseX >= x + listWidth - 21) {
                ClientPrefs.toggleFavorite(entry.id());
                if (mode == 1) {
                    refilter();
                }
            } else {
                choose(entry);
            }
            return true;
        }
        draggingPreview = inPreview(mouseX, mouseY);
        return draggingPreview;
    }

    private void scrollTo(double mouseY) {
        double fraction = Mth.clamp((mouseY - listTop()) / (visibleRows() * ROW_HEIGHT), 0.0, 1.0);
        scroll = (int) Math.round(fraction * Math.max(0, filtered.size() - visibleRows()));
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (draggingScroll) {
            scrollTo(mouseY);
            return true;
        }
        if (draggingPreview) {
            previewTurn += (float) deltaX;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingScroll = false;
        draggingPreview = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (dropdown != null) {
            dropdown.scroll(verticalAmount);
            return true;
        }
        if (mouseX >= left && mouseX < left + listWidth + 8) {
            scroll = Mth.clamp(scroll - (int) Math.signum(verticalAmount) * 2, 0, Math.max(0, filtered.size() - visibleRows()));
            return true;
        }
        if (inPreview(mouseX, mouseY)) {
            zoom = Mth.clamp(zoom + (float) verticalAmount * 0.1f, 0.5f, 2f);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private void move(int amount) {
        if (filtered.isEmpty()) {
            return;
        }
        int current = -1;
        for (int index = 0; index < filtered.size(); index++) {
            if (filtered.get(index).id().equals(data.species())) {
                current = index;
                break;
            }
        }
        int index = current < 0 ? 0 : Mth.clamp(current + amount, 0, filtered.size() - 1);
        EditBox searchBox = fields.isEmpty() ? null : fields.get(0);
        boolean searching = getFocused() == searchBox;
        if (index < scroll) {
            scroll = index;
        }
        if (index >= scroll + visibleRows()) {
            scroll = index - visibleRows() + 1;
        }
        choose(filtered.get(index));
        if (searching && !fields.isEmpty()) {
            setFocused(fields.get(0));
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (dropdown != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                dropdown = null;
            }
            return true;
        }
        switch (keyCode) {
            case GLFW.GLFW_KEY_UP -> move(-1);
            case GLFW.GLFW_KEY_DOWN -> move(1);
            case GLFW.GLFW_KEY_PAGE_UP -> move(-visibleRows());
            case GLFW.GLFW_KEY_PAGE_DOWN -> move(visibleRows());
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                if (getFocused() instanceof PngButton) {
                    return super.keyPressed(keyCode, scanCode, modifiers);
                }
                confirm();
            }
            case GLFW.GLFW_KEY_D -> {
                if (!hasControlDown()) {
                    return super.keyPressed(keyCode, scanCode, modifiers);
                }
                ClientPrefs.toggleFavorite(data.species());
                if (mode == 1) {
                    refilter();
                }
            }
            default -> {
                return super.keyPressed(keyCode, scanCode, modifiers);
            }
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
