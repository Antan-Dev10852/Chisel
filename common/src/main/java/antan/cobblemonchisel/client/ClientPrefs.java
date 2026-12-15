package antan.cobblemonchisel.client;

import antan.cobblemonchisel.CobblemonChisel;
import antan.cobblemonchisel.Platform;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class ClientPrefs {
    public static final class PrefsData {
        public List<String> favorites = new ArrayList<>();
        public List<String> recent = new ArrayList<>();
        public int recentLimit = 20;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static PrefsData data = new PrefsData();

    private ClientPrefs() {
    }

    public static PrefsData data() {
        return data;
    }

    private static Path path() {
        return Platform.get().configDir().resolve("cobblemonchisel_client.json");
    }

    public static void load() {
        try {
            Path path = path();
            if (Files.exists(path)) {
                PrefsData loaded = GSON.fromJson(Files.readString(path), PrefsData.class);
                data = loaded == null ? new PrefsData() : loaded;
            }
        } catch (IOException | RuntimeException e) {
            CobblemonChisel.LOGGER.error("Could not load client preferences", e);
        }
    }

    private static void save() {
        try {
            Files.writeString(path(), GSON.toJson(data));
        } catch (IOException | RuntimeException e) {
            CobblemonChisel.LOGGER.error("Could not save client preferences", e);
        }
    }

    public static void toggleFavorite(String id) {
        if (!data.favorites.remove(id)) {
            data.favorites.add(id);
        }
        save();
    }

    public static void remember(String id) {
        data.recent.remove(id);
        data.recent.add(0, id);
        int limit = Math.max(data.recentLimit, 0);
        while (data.recent.size() > limit) {
            data.recent.remove(data.recent.size() - 1);
        }
        save();
    }
}
