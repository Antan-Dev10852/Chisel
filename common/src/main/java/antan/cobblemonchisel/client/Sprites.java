package antan.cobblemonchisel.client;

import antan.cobblemonchisel.CobblemonChisel;
import net.minecraft.resources.ResourceLocation;

import java.util.Set;

public final class Sprites {
    public static final ResourceLocation PANEL = of("panel");
    public static final ResourceLocation INSET = of("inset");
    public static final ResourceLocation PREVIEW = of("preview");
    public static final ResourceLocation BUTTON = of("button");
    public static final ResourceLocation BUTTON_HOVER = of("button_hover");
    public static final ResourceLocation BUTTON_DISABLED = of("button_disabled");
    public static final ResourceLocation BUTTON_SELECTED = of("button_selected");
    public static final ResourceLocation ROW = of("row");
    public static final ResourceLocation ROW_HOVER = of("row_hover");
    public static final ResourceLocation ROW_SELECTED = of("row_selected");
    public static final ResourceLocation FIELD = of("field");
    public static final ResourceLocation FIELD_FOCUSED = of("field_focused");
    public static final ResourceLocation HANDLE = of("handle");
    public static final ResourceLocation HANDLE_HOVER = of("handle_hover");
    public static final ResourceLocation SCROLL_TRACK = of("scroll_track");
    public static final ResourceLocation SCROLL_THUMB = of("scroll_thumb");
    public static final ResourceLocation TITLE = of("title");
    public static final ResourceLocation GRID = of("grid");
    public static final ResourceLocation DISC = of("disc");

    private static final Set<String> TYPES = Set.of(
        "normal", "fire", "water", "grass", "electric", "ice", "fighting", "poison", "ground",
        "flying", "psychic", "bug", "rock", "ghost", "dragon", "dark", "steel", "fairy"
    );

    private Sprites() {
    }

    public static ResourceLocation type(String name) {
        return of("type_" + (TYPES.contains(name) ? name : "unknown"));
    }

    public static ResourceLocation of(String name) {
        return CobblemonChisel.id(name);
    }
}
