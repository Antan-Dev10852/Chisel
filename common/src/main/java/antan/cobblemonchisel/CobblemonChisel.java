package antan.cobblemonchisel;

import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CobblemonChisel {
    public static final String MOD_ID = "cobblemonchisel";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private CobblemonChisel() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void init() {
        ChiselConfig.load();
        Content.init();
    }
}
