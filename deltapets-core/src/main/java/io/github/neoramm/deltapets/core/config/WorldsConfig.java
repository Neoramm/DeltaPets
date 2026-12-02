package io.github.neoramm.deltapets.core.config;

import io.github.neoramm.deltapets.api.model.PetArchetype;
import io.github.neoramm.deltapets.core.config.YamlStreamReader.YamlMap;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.io.Reader;
import java.io.StringReader;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Per-world pet restrictions, active slot limits, permissions, and archetype overrides loaded from {@code worlds.yml}.
 */
public final class WorldsConfig {

    /**
     * Sentinel indicating no world-level cap is imposed on active pet slots.
     */
    public static final int UNLIMITED = -1;

    private static final WorldRule GLOBAL_DEFAULT = new WorldRule("*", true, UNLIMITED, null, null, Map.of());
    private static final WorldsConfig DEFAULTS = new WorldsConfig(GLOBAL_DEFAULT, Map.of());

    private final WorldRule defaultRule;
    private final Map<String, WorldRule> worldRules;

    /**
     * Creates a world configuration with a fallback rule and explicit per-world rules.
     */
    public WorldsConfig(final @NotNull WorldRule defaultRule, final @NotNull Map<String, WorldRule> worldRules) {
        this.defaultRule = Objects.requireNonNull(defaultRule, "defaultRule");
        Objects.requireNonNull(worldRules, "worldRules");
        this.worldRules = Map.copyOf(worldRules);
    }

    /**
     * Returns an unrestricted world configuration allowing pets with default archetypes everywhere.
     */
    public static @NotNull WorldsConfig defaults() {
        return DEFAULTS;
    }

    /**
     * Loads and validates {@code worlds.yml} from the given filesystem path.
     */
    public static @NotNull WorldsConfig load(final @NotNull Path file) {
        return fromMap(YamlStreamReader.loadFile(file));
    }

    /**
     * Parses and validates {@code worlds.yml} content from a character reader.
     */
    public static @NotNull WorldsConfig parse(final @NotNull Reader reader) {
        return fromMap(YamlStreamReader.parseMap("worlds.yml", reader));
    }

    /**
     * Parses and validates {@code worlds.yml} content from a YAML string.
     */
    public static @NotNull WorldsConfig parse(final @NotNull String yaml) {
        Objects.requireNonNull(yaml, "yaml");
        return parse(new StringReader(yaml));
    }

    /**
     * Returns the effective restriction rule for {@code worldName}, falling back to defaults if unconfigured.
     */
    public @NotNull WorldRule ruleFor(final @NotNull String worldName) {
        Objects.requireNonNull(worldName, "worldName");
        final WorldRule rule = worldRules.get(worldName);
        return rule != null ? rule : defaultRule;
    }

    /**
     * Returns the explicit rule declared for {@code worldName}, or {@code null} if using global defaults.
     */
    public @Nullable WorldRule explicitRule(final @NotNull String worldName) {
        Objects.requireNonNull(worldName, "worldName");
        return worldRules.get(worldName);
    }

    /**
     * Checks whether pet summoning is permitted inside {@code worldName}.
     */
    public boolean isPetsAllowed(final @NotNull String worldName) {
        return ruleFor(worldName).petsAllowed();
    }

    /**
     * Returns the maximum active pets allowed in {@code worldName}, or {@link #UNLIMITED} when uncapped.
     */
    public int maxActivePets(final @NotNull String worldName) {
        return ruleFor(worldName).maxActivePets();
    }

    /**
     * Returns the permission node required to summon pets in {@code worldName}, or {@code null} if unrestricted.
     */
    public @Nullable String requiredPermission(final @NotNull String worldName) {
        return ruleFor(worldName).requiredPermission();
    }

    /**
     * Resolves the effective pet archetype inside {@code worldName} after applying any world overrides.
     */
    public @NotNull PetArchetype resolveArchetype(
            final @NotNull String worldName,
            final @NotNull PetArchetype original
    ) {
        Objects.requireNonNull(original, "original");
        return ruleFor(worldName).resolveArchetype(original);
    }

    /**
     * Returns the fallback rule applied to worlds without an explicit override entry.
     */
    public @NotNull WorldRule defaultRule() {
        return defaultRule;
    }

    /**
     * Returns an immutable map of all explicit per-world rules keyed by world name.
     */
    public @NotNull @Unmodifiable Map<String, WorldRule> worldRules() {
        return worldRules;
    }

    private static WorldsConfig fromMap(final YamlMap root) {
        if (root.isEmpty()) return DEFAULTS;
        final WorldRule defaultRule = root.contains("defaults")
                ? parseRule("*", root.sectionOrEmpty("defaults"), GLOBAL_DEFAULT)
                : GLOBAL_DEFAULT;
        final YamlMap worldsSection = root.sectionOrEmpty("worlds");
        if (worldsSection.isEmpty()) return new WorldsConfig(defaultRule, Map.of());
        final Map<String, WorldRule> parsedRules = new HashMap<>(worldsSection.rawMap().size() * 2);
        for (final String worldName : worldsSection.rawMap().keySet()) {
            if (worldName.isBlank()) throw new IllegalArgumentException("world name must not be blank");
            final YamlMap section = worldsSection.sectionOrEmpty(worldName);
            parsedRules.put(worldName, parseRule(worldName, section, defaultRule));
        }
        return new WorldsConfig(defaultRule, parsedRules);
    }

    private static WorldRule parseRule(
            final String worldName,
            final YamlMap section,
            final WorldRule fallback
    ) {
        final boolean petsAllowed = section.bool("pets-allowed", fallback.petsAllowed());
        final int maxActivePets = section.intValue("max-active-pets", fallback.maxActivePets());
        final String permission = section.contains("permission")
                ? normalizeOptional(section.optionalString("permission"))
                : fallback.requiredPermission();
        final PetArchetype forcedArchetype;
        if (section.contains("archetype-override")) {
            final String rawForced = normalizeOptional(section.optionalString("archetype-override"));
            forcedArchetype = rawForced == null
                    ? null
                    : YamlMap.parseEnum(PetArchetype.class, rawForced, "archetype-override");
        } else {
            forcedArchetype = fallback.forcedArchetype();
        }
        final Map<PetArchetype, PetArchetype> overrides;
        if (section.contains("archetype-overrides")) {
            final YamlMap map = section.sectionOrEmpty("archetype-overrides");
            final Map<PetArchetype, PetArchetype> parsed = new EnumMap<>(PetArchetype.class);
            for (final String sourceKey : map.rawMap().keySet()) {
                final PetArchetype from = YamlMap.parseEnum(PetArchetype.class, sourceKey, "archetype-overrides");
                final PetArchetype to = YamlMap.parseEnum(
                        PetArchetype.class,
                        map.requireNonBlankString(sourceKey),
                        "archetype-overrides." + sourceKey
                );
                parsed.put(from, to);
            }
            overrides = Map.copyOf(parsed);
        } else {
            overrides = fallback.archetypeOverrides();
        }
        return new WorldRule(worldName, petsAllowed, maxActivePets, permission, forcedArchetype, overrides);
    }

    private static @Nullable String normalizeOptional(final @Nullable String value) {
        return value == null || value.isBlank() ? null : value;
    }

    /**
     * Immutable rule specifying pet limits, permissions, and archetype remapping for a world.
     */
    public record WorldRule(
            @NotNull String worldName,
            boolean petsAllowed,
            int maxActivePets,
            @Nullable String requiredPermission,
            @Nullable PetArchetype forcedArchetype,
            @NotNull @Unmodifiable Map<PetArchetype, PetArchetype> archetypeOverrides
    ) {

        /**
         * Validates world rule bounds and creates an immutable snapshot of archetype overrides.
         */
        public WorldRule {
            Objects.requireNonNull(worldName, "worldName");
            Objects.requireNonNull(archetypeOverrides, "archetypeOverrides");
            if (worldName.isBlank()) throw new IllegalArgumentException("worldName must not be blank");
            if (maxActivePets < UNLIMITED) throw new IllegalArgumentException("maxActivePets must be >= -1");
            if (requiredPermission != null && requiredPermission.isBlank()) {
                throw new IllegalArgumentException("requiredPermission must not be blank");
            }
            archetypeOverrides = Map.copyOf(archetypeOverrides);
        }

        /**
         * Resolves the effective archetype for a pet in this world by applying overrides or forced rules.
         */
        public @NotNull PetArchetype resolveArchetype(final @NotNull PetArchetype original) {
            Objects.requireNonNull(original, "original");
            final PetArchetype mapped = archetypeOverrides.get(original);
            if (mapped != null) return mapped;
            return forcedArchetype != null ? forcedArchetype : original;
        }
    }
}
