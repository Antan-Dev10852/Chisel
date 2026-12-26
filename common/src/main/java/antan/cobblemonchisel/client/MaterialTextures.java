package antan.cobblemonchisel.client;

import antan.cobblemonchisel.CobblemonChisel;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public final class MaterialTextures {
    private record Key(ResourceLocation source, String material) {
    }

    private record Palette(int dark, int light, int grain) {
    }

    private static final Map<String, Palette> PALETTES = Map.of(
        "stone", new Palette(0x3E3E40, 0xC4C4C2, 18),
        "marble", new Palette(0x9C9A98, 0xFBFAF6, 7),
        "bronze", new Palette(0x3A2010, 0xE0A266, 9),
        "gold", new Palette(0x6B4A00, 0xFFF08A, 6),
        "crystal", new Palette(0x2E6E9E, 0xE6FBFF, 4)
    );
    private static final Map<Key, ResourceLocation> CACHE = new HashMap<>();

    private MaterialTextures() {
    }

    public static ResourceLocation of(ResourceLocation source, String material) {
        Palette palette = PALETTES.get(material);
        if (palette == null) {
            return source;
        }
        return CACHE.computeIfAbsent(new Key(source, material), key -> create(key, palette));
    }

    private static ResourceLocation create(Key key, Palette palette) {
        var resource = Minecraft.getInstance().getResourceManager().getResource(key.source());
        if (resource.isEmpty()) {
            return key.source();
        }
        try (InputStream stream = resource.get().open()) {
            NativeImage image = NativeImage.read(stream);
            for (int x = 0; x < image.getWidth(); x++) {
                for (int y = 0; y < image.getHeight(); y++) {
                    image.setPixelRGBA(x, y, shade(image.getPixelRGBA(x, y), x, y, palette));
                }
            }
            ResourceLocation id = CobblemonChisel.id("material/" + key.material() + "/" + key.source().getNamespace() + "/" + key.source().getPath());
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
            return id;
        } catch (IOException e) {
            CobblemonChisel.LOGGER.error("Could not build {} texture from {}", key.material(), key.source(), e);
            return key.source();
        }
    }

    private static int shade(int pixel, int x, int y, Palette palette) {
        int alpha = pixel >>> 24;
        if (alpha == 0) {
            return pixel;
        }
        float luma = ((pixel & 255) * 0.299f + ((pixel >> 8) & 255) * 0.587f + ((pixel >> 16) & 255) * 0.114f) / 255f;
        int noise = Math.floorMod((x * 73856093) ^ (y * 19349663), palette.grain() * 2 + 1) - palette.grain();
        int red = channel(palette, 16, luma, noise);
        int green = channel(palette, 8, luma, noise);
        int blue = channel(palette, 0, luma, noise);
        if (palette == PALETTES.get("crystal")) {
            alpha = alpha * 170 / 255;
        }
        return (alpha << 24) | (blue << 16) | (green << 8) | red;
    }

    private static int channel(Palette palette, int shift, float luma, int noise) {
        int dark = (palette.dark() >> shift) & 255;
        int light = (palette.light() >> shift) & 255;
        return Mth.clamp(Math.round(Mth.lerp(luma, (float) dark, (float) light)) + noise, 0, 255);
    }
}
