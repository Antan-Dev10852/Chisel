package antan.cobblemonchisel;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.pokemon.Species;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

public record StatueData(
    String species,
    List<String> aspects,
    float scale,
    float yaw,
    float offsetX,
    float offsetY,
    float offsetZ,
    String pose,
    boolean frozen,
    float frame,
    String pedestal,
    float pitch,
    float roll,
    String material,
    String plaque,
    String action
) {
    public static final List<String> MATERIALS = List.of("", "stone", "marble", "bronze", "gold", "crystal");
    public static final List<String> ACTIONS = List.of("", "cry", "animate", "both");
    public static final StatueData DEFAULT = new StatueData("cobblemon:bulbasaur", List.of(), 1f, 0f, 0f, 0f, 0f, "", false, 0f, "", 0f, 0f, "", "", "");

    public static final Codec<StatueData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("species").forGetter(StatueData::species),
        Codec.STRING.listOf().fieldOf("aspects").forGetter(StatueData::aspects),
        Codec.FLOAT.fieldOf("scale").forGetter(StatueData::scale),
        Codec.FLOAT.fieldOf("yaw").forGetter(StatueData::yaw),
        Codec.FLOAT.fieldOf("offset_x").forGetter(StatueData::offsetX),
        Codec.FLOAT.fieldOf("offset_y").forGetter(StatueData::offsetY),
        Codec.FLOAT.fieldOf("offset_z").forGetter(StatueData::offsetZ),
        Codec.STRING.fieldOf("pose").forGetter(StatueData::pose),
        Codec.BOOL.fieldOf("frozen").forGetter(StatueData::frozen),
        Codec.FLOAT.fieldOf("frame").forGetter(StatueData::frame),
        Codec.STRING.optionalFieldOf("pedestal", "").forGetter(StatueData::pedestal),
        Codec.FLOAT.optionalFieldOf("pitch", 0f).forGetter(StatueData::pitch),
        Codec.FLOAT.optionalFieldOf("roll", 0f).forGetter(StatueData::roll),
        Codec.STRING.optionalFieldOf("material", "").forGetter(StatueData::material),
        Codec.STRING.optionalFieldOf("plaque", "").forGetter(StatueData::plaque),
        Codec.STRING.optionalFieldOf("action", "").forGetter(StatueData::action)
    ).apply(instance, StatueData::new));

    public ResourceLocation speciesId() {
        return ResourceLocation.tryParse(species);
    }

    public Species resolveSpecies() {
        ResourceLocation id = speciesId();
        return id == null ? null : PokemonSpecies.INSTANCE.getByIdentifier(id);
    }

    public StatueData turned(float degrees) {
        return withYaw(wrap(yaw + degrees));
    }

    public StatueData withSpecies(String value) {
        return new StatueData(value, aspects, scale, yaw, offsetX, offsetY, offsetZ, pose, frozen, frame, pedestal, pitch, roll, material, plaque, action);
    }

    public StatueData withAspects(List<String> value) {
        return new StatueData(species, List.copyOf(value), scale, yaw, offsetX, offsetY, offsetZ, pose, frozen, frame, pedestal, pitch, roll, material, plaque, action);
    }

    public StatueData withScale(float value) {
        return new StatueData(species, aspects, value, yaw, offsetX, offsetY, offsetZ, pose, frozen, frame, pedestal, pitch, roll, material, plaque, action);
    }

    public StatueData withYaw(float value) {
        return new StatueData(species, aspects, scale, value, offsetX, offsetY, offsetZ, pose, frozen, frame, pedestal, pitch, roll, material, plaque, action);
    }

    public StatueData withOffsetX(float value) {
        return new StatueData(species, aspects, scale, yaw, value, offsetY, offsetZ, pose, frozen, frame, pedestal, pitch, roll, material, plaque, action);
    }

    public StatueData withOffsetY(float value) {
        return new StatueData(species, aspects, scale, yaw, offsetX, value, offsetZ, pose, frozen, frame, pedestal, pitch, roll, material, plaque, action);
    }

    public StatueData withOffsetZ(float value) {
        return new StatueData(species, aspects, scale, yaw, offsetX, offsetY, value, pose, frozen, frame, pedestal, pitch, roll, material, plaque, action);
    }

    public StatueData withPose(String value) {
        return new StatueData(species, aspects, scale, yaw, offsetX, offsetY, offsetZ, value, frozen, frame, pedestal, pitch, roll, material, plaque, action);
    }

    public StatueData withFrozen(boolean value) {
        return new StatueData(species, aspects, scale, yaw, offsetX, offsetY, offsetZ, pose, value, frame, pedestal, pitch, roll, material, plaque, action);
    }

    public StatueData withFrame(float value) {
        return new StatueData(species, aspects, scale, yaw, offsetX, offsetY, offsetZ, pose, frozen, value, pedestal, pitch, roll, material, plaque, action);
    }

    public StatueData withPedestal(String value) {
        return new StatueData(species, aspects, scale, yaw, offsetX, offsetY, offsetZ, pose, frozen, frame, value, pitch, roll, material, plaque, action);
    }

    public StatueData withPitch(float value) {
        return new StatueData(species, aspects, scale, yaw, offsetX, offsetY, offsetZ, pose, frozen, frame, pedestal, value, roll, material, plaque, action);
    }

    public StatueData withRoll(float value) {
        return new StatueData(species, aspects, scale, yaw, offsetX, offsetY, offsetZ, pose, frozen, frame, pedestal, pitch, value, material, plaque, action);
    }

    public StatueData withMaterial(String value) {
        return new StatueData(species, aspects, scale, yaw, offsetX, offsetY, offsetZ, pose, frozen, frame, pedestal, pitch, roll, value, plaque, action);
    }

    public StatueData withPlaque(String value) {
        return new StatueData(species, aspects, scale, yaw, offsetX, offsetY, offsetZ, pose, frozen, frame, pedestal, pitch, roll, material, value, action);
    }

    public StatueData withAction(String value) {
        return new StatueData(species, aspects, scale, yaw, offsetX, offsetY, offsetZ, pose, frozen, frame, pedestal, pitch, roll, material, plaque, value);
    }

    public StatueData sanitized(ChiselConfig config) {
        List<String> cleanAspects = new ArrayList<>();
        for (String aspect : aspects) {
            if (aspect != null && !aspect.isBlank() && aspect.length() <= 64 && !cleanAspects.contains(aspect) && cleanAspects.size() < 32) {
                cleanAspects.add(aspect);
            }
        }
        String cleanPose = pose.length() > 64 ? pose.substring(0, 64) : pose;
        return new StatueData(
            species,
            List.copyOf(cleanAspects),
            Mth.clamp(finite(scale, 1f), config.minScale, config.maxScale),
            wrap(finite(yaw, 0f)),
            Mth.clamp(finite(offsetX, 0f), -config.maxHorizontalOffset, config.maxHorizontalOffset),
            Mth.clamp(finite(offsetY, 0f), config.minVerticalOffset, config.maxVerticalOffset),
            Mth.clamp(finite(offsetZ, 0f), -config.maxHorizontalOffset, config.maxHorizontalOffset),
            cleanPose,
            frozen,
            Mth.clamp(finite(frame, 0f), 0f, (float) config.maxFrameTicks),
            config.pedestalBlocks.contains(pedestal) ? pedestal : "",
            Mth.clamp(finite(pitch, 0f), -180f, 180f),
            Mth.clamp(finite(roll, 0f), -180f, 180f),
            MATERIALS.contains(material) ? material : "",
            plaque.length() > 48 ? plaque.substring(0, 48) : plaque,
            ACTIONS.contains(action) ? action : ""
        );
    }

    private static float wrap(float value) {
        return ((value % 360f) + 360f) % 360f;
    }

    private static float finite(float value, float fallback) {
        return Float.isFinite(value) ? value : fallback;
    }
}
