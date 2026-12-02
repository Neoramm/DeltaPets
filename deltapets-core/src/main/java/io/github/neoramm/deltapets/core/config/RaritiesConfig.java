package io.github.neoramm.deltapets.core.config;

import io.github.neoramm.deltapets.api.model.PetRarity;
import io.github.neoramm.deltapets.core.config.YamlStreamReader.YamlMap;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.io.Reader;
import java.io.StringReader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable rarity catalog loaded from {@code rarities.yml} providing O(1) lookup by rarity identifier.
 */
public final class RaritiesConfig {

    private static final Comparator<PetRarity> RARITY_ORDER =
            Comparator.comparingInt(PetRarity::weightOrder).thenComparing(PetRarity::id);

    private static final RaritiesConfig DEFAULTS = of(List.of(
            new PetRarity(PetRarity.COMMON, "Common", "<gray>", 1, 1.0, 50, 1),
            new PetRarity(PetRarity.UNCOMMON, "Uncommon", "<green>", 2, 1.15, 60, 3),
            new PetRarity(PetRarity.RARE, "Rare", "<blue>", 3, 1.3, 75, 5),
            new PetRarity(PetRarity.EPIC, "Epic", "<dark_purple>", 4, 1.5, 90, 10),
            new PetRarity(PetRarity.LEGENDARY, "Legendary", "<gold>", 5, 1.8, 100, 15),
            new PetRarity(PetRarity.MYTHICAL, "Mythical", "<light_purple>", 6, 2.1, 100, 20),
            new PetRarity(PetRarity.DIVINE, "Divine", "<aqua>", 7, 2.5, 120, 25)
    ));

    private final Map<String, PetRarity> byNormalizedId;
    private final List<PetRarity> ordered;

    private RaritiesConfig(final Map<String, PetRarity> byNormalizedId, final List<PetRarity> ordered) {
        this.byNormalizedId = byNormalizedId;
        this.ordered = ordered;
    }

    /**
     * Returns the built-in seven-tier rarity catalog from common through divine.
     */
    public static @NotNull RaritiesConfig defaults() {
        return DEFAULTS;
    }

    /**
     * Builds a validated rarity configuration indexed for O(1) case-insensitive identifier lookup.
     */
    public static @NotNull RaritiesConfig of(final @NotNull Collection<PetRarity> rarities) {
        Objects.requireNonNull(rarities, "rarities");
        if (rarities.isEmpty()) return new RaritiesConfig(Map.of(), List.of());
        final Map<String, PetRarity> map = new HashMap<>(rarities.size() * 2);
        final List<PetRarity> sorted = new ArrayList<>(rarities.size());
        for (final PetRarity rarity : rarities) {
            Objects.requireNonNull(rarity, "rarity");
            final String key = normalizeId(rarity.id());
            if (map.putIfAbsent(key, rarity) != null) {
                throw new IllegalArgumentException("Duplicate rarity identifier: " + rarity.id());
            }
            sorted.add(rarity);
        }
        sorted.sort(RARITY_ORDER);
        return new RaritiesConfig(Map.copyOf(map), List.copyOf(sorted));
    }

    /**
     * Loads and validates {@code rarities.yml} from the given filesystem path.
     */
    public static @NotNull RaritiesConfig load(final @NotNull Path file) {
        return fromMap(YamlStreamReader.loadFile(file));
    }

    /**
     * Parses and validates {@code rarities.yml} content from a character reader.
     */
    public static @NotNull RaritiesConfig parse(final @NotNull Reader reader) {
        return fromMap(YamlStreamReader.parseMap("rarities.yml", reader));
    }

    /**
     * Parses and validates {@code rarities.yml} content from a YAML string.
     */
    public static @NotNull RaritiesConfig parse(final @NotNull String yaml) {
        Objects.requireNonNull(yaml, "yaml");
        return parse(new StringReader(yaml));
    }

    /**
     * Looks up a rarity tier by identifier in O(1) time, or returns {@code null} if undefined.
     */
    public @Nullable PetRarity find(final @NotNull String id) {
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) return null;
        return byNormalizedId.get(normalizeId(id));
    }

    /**
     * Retrieves a registered rarity tier by identifier, throwing if missing.
     */
    public @NotNull PetRarity require(final @NotNull String id) {
        final PetRarity rarity = find(id);
        if (rarity == null) throw new IllegalArgumentException("Unknown pet rarity: " + id);
        return rarity;
    }

    /**
     * Checks whether a rarity tier exists for the given identifier.
     */
    public boolean contains(final @NotNull String id) {
        return find(id) != null;
    }

    /**
     * Returns an unmodifiable list of all rarity tiers sorted by weight order.
     */
    public @NotNull @Unmodifiable List<PetRarity> all() {
        return ordered;
    }

    /**
     * Returns the number of configured rarity tiers.
     */
    public int size() {
        return ordered.size();
    }

    private static RaritiesConfig fromMap(final YamlMap root) {
        if (root.isEmpty()) return DEFAULTS;
        final YamlMap section = root.contains("rarities") ? root.sectionOrEmpty("rarities") : root;
        if (section.isEmpty()) return of(List.of());
        final List<PetRarity> parsed = new ArrayList<>(section.rawMap().size());
        int index = 1;
        for (final String id : section.rawMap().keySet()) {
            final YamlMap entry = section.sectionOrEmpty(id);
            final String displayName = entry.string("display-name", id);
            final String color = entry.string("color", entry.string("mini-message-color", "<white>"));
            final int weightOrder = entry.intValue("weight-order", index);
            final double statMultiplier = entry.doubleValue("stat-multiplier", 1.0);
            final int maxLevel = entry.intValue("max-level", 100);
            final int petScorePoints = entry.intValue("pet-score-points", entry.intValue("pet-score", 0));
            parsed.add(new PetRarity(id, displayName, color, weightOrder, statMultiplier, maxLevel, petScorePoints));
            index++;
        }
        return of(parsed);
    }

    private static String normalizeId(final String id) {
        return id.trim().toUpperCase(Locale.ROOT);
    }
}
