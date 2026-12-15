package antan.cobblemonchisel.client;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.pokemon.feature.ChoiceSpeciesFeatureProvider;
import com.cobblemon.mod.common.api.pokemon.feature.FlagSpeciesFeatureProvider;
import com.cobblemon.mod.common.api.pokemon.feature.SpeciesFeatureProvider;
import com.cobblemon.mod.common.api.pokemon.feature.SpeciesFeatures;
import com.cobblemon.mod.common.pokemon.FormData;
import com.cobblemon.mod.common.pokemon.Species;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class SpeciesCatalog {
    public record CatalogEntry(String id, Species species, String name, int dex, List<String> types, String generation) {
    }

    public record FormChoice(String name, List<String> aspects) {
    }

    private static final Pattern GENERATION = Pattern.compile("gen\\d+[a-z]*");

    private SpeciesCatalog() {
    }

    public static List<CatalogEntry> entries(List<String> blacklist) {
        List<CatalogEntry> result = new ArrayList<>();
        for (Species species : PokemonSpecies.INSTANCE.getSpecies()) {
            String id = species.getResourceIdentifier().toString();
            if (!species.getImplemented() || blacklist.contains(id)) {
                continue;
            }
            List<String> types = new ArrayList<>();
            types.add(species.getPrimaryType().getName().toLowerCase(Locale.ROOT));
            if (species.getSecondaryType() != null) {
                types.add(species.getSecondaryType().getName().toLowerCase(Locale.ROOT));
            }
            String generation = species.getLabels().stream().filter(label -> GENERATION.matcher(label).matches()).findFirst().orElse("");
            result.add(new CatalogEntry(id, species, species.getTranslatedName().getString(), species.getNationalPokedexNumber(), types, generation));
        }
        return result;
    }

    public static List<FormChoice> forms(Species species) {
        List<FormChoice> result = new ArrayList<>();
        result.add(new FormChoice("Normal", List.of()));
        for (FormData form : species.getForms()) {
            if (!form.getAspects().isEmpty()) {
                result.add(new FormChoice(form.getName(), new ArrayList<>(form.getAspects())));
            }
        }
        return result;
    }

    public static List<String> variants(Species species) {
        List<String> result = new ArrayList<>();
        result.add("");
        try {
            for (SpeciesFeatureProvider<?> provider : SpeciesFeatures.INSTANCE.getFeaturesFor(species)) {
                if (provider instanceof ChoiceSpeciesFeatureProvider choice) {
                    result.addAll(choice.getAllAspects());
                } else if (provider instanceof FlagSpeciesFeatureProvider flag) {
                    result.addAll(flag.getKeys());
                }
            }
        } catch (RuntimeException ignored) {
            return result.stream().filter(value -> !value.equals("shiny")).distinct().toList();
        }
        return result.stream().filter(value -> !value.equals("shiny")).distinct().toList();
    }
}
