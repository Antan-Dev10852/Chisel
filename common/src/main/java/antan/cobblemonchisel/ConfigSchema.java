package antan.cobblemonchisel;

import java.lang.reflect.Field;
import java.util.List;

public final class ConfigSchema {
    public enum Side { CLIENT, SERVER }

    public enum Kind { BOOL, INT, FLOAT, CHOICE, LIST, TEXT }

    public record Entry(String name, Side side, Kind kind, float min, float max, float step, List<String> choices, boolean restart) {
    }

    private static Entry server(String name, Kind kind, float min, float max, float step) {
        return new Entry(name, Side.SERVER, kind, min, max, step, List.of(), false);
    }

    private static Entry server(String name, Kind kind) {
        return server(name, kind, 0f, 1f, 1f);
    }

    private static Entry client(String name, Kind kind, float min, float max, float step) {
        return new Entry(name, Side.CLIENT, kind, min, max, step, List.of(), false);
    }

    private static Entry client(String name, Kind kind) {
        return client(name, kind, 0f, 1f, 1f);
    }

    public static final List<Entry> ENTRIES = List.of(
        server("creativeOnlyCreate", Kind.BOOL),
        server("creativeOnlyPlace", Kind.BOOL),
        server("creativeOnlyBreak", Kind.BOOL),
        server("ownerOnly", Kind.BOOL),
        server("operatorLevel", Kind.INT, 0f, 4f, 1f),
        server("dropOnBreak", Kind.BOOL),
        server("rotateWithPlayer", Kind.BOOL),
        server("rotationSnap", Kind.FLOAT, 0f, 90f, 1f),
        server("rotationStep", Kind.FLOAT, 1f, 90f, 1f),
        server("collision", Kind.BOOL),
        server("moveEntitiesOutOfWay", Kind.BOOL),
        server("airPlacement", Kind.BOOL),
        server("minScale", Kind.FLOAT, 0.05f, 1f, 0.05f),
        server("maxScale", Kind.FLOAT, 1f, 50f, 0.5f),
        server("maxHorizontalOffset", Kind.FLOAT, 0f, 4f, 0.05f),
        server("minVerticalOffset", Kind.FLOAT, -4f, 0f, 0.05f),
        server("maxVerticalOffset", Kind.FLOAT, 0f, 8f, 0.05f),
        server("maxFrameTicks", Kind.INT, 20f, 2000f, 10f),
        server("effects", Kind.BOOL),
        server("pedestalHeight", Kind.FLOAT, 0.0625f, 2f, 0.0625f),
        server("costPerStatue", Kind.INT, 0f, 64f, 1f),
        server("costItem", Kind.TEXT),
        server("speciesBlacklist", Kind.LIST),
        server("pedestalBlocks", Kind.LIST),
        client("animationsEnabled", Kind.BOOL),
        client("animationSpeed", Kind.FLOAT, 0.1f, 4f, 0.1f),
        client("listIcons", Kind.BOOL),
        client("itemModels", Kind.BOOL),
        client("ghostPreview", Kind.BOOL),
        client("ghostOpacity", Kind.FLOAT, 0.1f, 1f, 0.05f),
        client("maxStatueDistance", Kind.INT, 0f, 1024f, 8f),
        new Entry("renderMode", Side.CLIENT, Kind.CHOICE, 0f, 1f, 1f, List.of("world", "late", "block_entity"), true),
        client("debugRendering", Kind.BOOL)
    );

    private ConfigSchema() {
    }

    public static List<Entry> entries(Side side) {
        return ENTRIES.stream().filter(entry -> entry.side() == side).toList();
    }

    public static List<String> serverNames() {
        return entries(Side.SERVER).stream().map(Entry::name).toList();
    }

    public static List<String> clientNames() {
        return entries(Side.CLIENT).stream().map(Entry::name).toList();
    }

    private static Field field(String name) {
        try {
            Field field = ChiselConfig.class.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException e) {
            throw new IllegalArgumentException("Unknown config entry " + name, e);
        }
    }

    public static Object get(ChiselConfig config, String name) {
        try {
            return field(name).get(config);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void set(ChiselConfig config, String name, Object value) {
        try {
            field(name).set(config, value);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void copy(ChiselConfig from, ChiselConfig to, String name) {
        set(to, name, get(from, name));
    }
}
