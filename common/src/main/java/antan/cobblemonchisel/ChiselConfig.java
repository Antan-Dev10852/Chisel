package antan.cobblemonchisel;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

public final class ChiselConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ChiselConfig current = new ChiselConfig();

    public boolean creativeOnlyCreate = true;
    public boolean creativeOnlyPlace = true;
    public boolean creativeOnlyBreak = true;
    public boolean ownerOnly = true;
    public int operatorLevel = 2;
    public boolean dropOnBreak = true;
    public boolean rotateWithPlayer = true;
    public float rotationSnap = 45f;
    public boolean collision = false;
    public boolean moveEntitiesOutOfWay = true;
    public boolean airPlacement = true;
    public float minScale = 0.1f;
    public float maxScale = 10f;
    public float maxHorizontalOffset = 0.5f;
    public float minVerticalOffset = -0.5f;
    public float maxVerticalOffset = 1f;
    public int maxFrameTicks = 200;
    public List<String> speciesBlacklist = new ArrayList<>();
    public int maxStatueDistance = 0;
    public String renderMode = "world";
    public boolean debugRendering = false;
    public boolean animationsEnabled = true;
    public float animationSpeed = 1f;
    public boolean listIcons = true;
    public boolean itemModels = true;
    public float rotationStep = 15f;
    public boolean ghostPreview = true;
    public float ghostOpacity = 0.5f;
    public boolean effects = true;
    public float pedestalHeight = 0.25f;
    public String costItem = "minecraft:stone";
    public int costPerStatue = 8;
    public List<String> pedestalBlocks = new ArrayList<>(List.of(
        "minecraft:smooth_stone",
        "minecraft:polished_andesite",
        "minecraft:polished_deepslate",
        "minecraft:quartz_block",
        "minecraft:gold_block",
        "minecraft:oak_planks"
    ));

    private static ChiselConfig local;

    public static ChiselConfig current() {
        return current;
    }

    public void normalize() {
        minScale = Math.max(minScale, 0.05f);
        maxScale = Math.max(maxScale, minScale);
        operatorLevel = Math.max(0, Math.min(4, operatorLevel));
        rotationSnap = Math.max(rotationSnap, 0f);
        rotationStep = Math.max(rotationStep, 1f);
        maxHorizontalOffset = Math.max(maxHorizontalOffset, 0f);
        minVerticalOffset = Math.min(minVerticalOffset, 0f);
        maxVerticalOffset = Math.max(maxVerticalOffset, 0f);
        maxFrameTicks = Math.max(maxFrameTicks, 1);
        maxStatueDistance = Math.max(maxStatueDistance, 0);
        animationSpeed = Math.max(0.01f, Math.min(16f, animationSpeed));
        ghostOpacity = Math.max(0.1f, Math.min(1f, ghostOpacity));
        pedestalHeight = Math.max(0.0625f, Math.min(2f, pedestalHeight));
        if (renderMode == null || !List.of("world", "late", "block_entity").contains(renderMode)) {
            renderMode = "world";
        }
        costPerStatue = Math.max(0, Math.min(64, costPerStatue));
        if (costItem == null || ResourceLocation.tryParse(costItem) == null) {
            costItem = "minecraft:stone";
        }
        speciesBlacklist = clean(speciesBlacklist, false);
        pedestalBlocks = clean(pedestalBlocks, true);
    }

    private static List<String> clean(Collection<String> source, boolean identifiersOnly) {
        if (source == null) {
            return new ArrayList<>();
        }
        return source.stream()
            .filter(value -> value != null)
            .map(String::trim)
            .filter(value -> !value.isEmpty())
            .filter(value -> !identifiersOnly || ResourceLocation.tryParse(value) != null)
            .distinct()
            .collect(Collectors.toCollection(ArrayList::new));
    }

    public ChiselConfig copy() {
        ChiselConfig copy = GSON.fromJson(GSON.toJson(this), ChiselConfig.class);
        return copy == null ? new ChiselConfig() : copy;
    }

    private static Path path() {
        return Platform.get().configDir().resolve("cobblemonchisel.json");
    }

    public static void load() {
        try {
            Path path = path();
            if (Files.exists(path)) {
                ChiselConfig loaded = GSON.fromJson(Files.readString(path), ChiselConfig.class);
                current = loaded == null ? new ChiselConfig() : loaded;
            }
            current.normalize();
            save();
        } catch (IOException | RuntimeException e) {
            CobblemonChisel.LOGGER.error("Could not load config", e);
        }
    }

    public static void save() {
        try {
            ChiselConfig stored = current;
            if (local != null) {
                stored = current.copy();
                for (String name : ConfigSchema.serverNames()) {
                    ConfigSchema.copy(local, stored, name);
                }
            }
            Files.writeString(path(), GSON.toJson(stored));
        } catch (IOException | RuntimeException e) {
            CobblemonChisel.LOGGER.error("Could not save config", e);
        }
    }

    public static void sync(ChiselConfig server) {
        if (local == null) {
            local = current.copy();
        }
        ConfigSchema.serverNames().forEach(name -> ConfigSchema.copy(server, current, name));
        current.normalize();
    }

    public static void unsync() {
        if (local != null) {
            ConfigSchema.serverNames().forEach(name -> ConfigSchema.copy(local, current, name));
            local = null;
        }
    }

    public static String toJson(ChiselConfig config) {
        return GSON.toJson(config);
    }

    public static String toJson() {
        return toJson(current);
    }

    public static ChiselConfig parse(String json) {
        try {
            return GSON.fromJson(json, ChiselConfig.class);
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static void applyFrom(ChiselConfig source, Collection<String> names) {
        names.forEach(name -> ConfigSchema.copy(source, current, name));
        current.normalize();
        save();
    }
}
