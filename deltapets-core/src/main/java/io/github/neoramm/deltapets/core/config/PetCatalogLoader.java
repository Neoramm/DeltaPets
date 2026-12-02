package io.github.neoramm.deltapets.core.config;

import io.github.neoramm.deltapets.api.model.BedrockFallbackDefinition;
import io.github.neoramm.deltapets.api.model.EntityAppearanceData;
import io.github.neoramm.deltapets.api.model.HologramDefinition;
import io.github.neoramm.deltapets.api.model.PetArchetype;
import io.github.neoramm.deltapets.api.model.PetMovementMode;
import io.github.neoramm.deltapets.api.model.PetRarity;
import io.github.neoramm.deltapets.api.model.PetRenderBackend;
import io.github.neoramm.deltapets.api.model.PetSpecies;
import io.github.neoramm.deltapets.api.model.PhysicsDefinition;
import io.github.neoramm.deltapets.api.model.RenderDefinition;
import io.github.neoramm.deltapets.api.model.SkinDefinition;
import io.github.neoramm.deltapets.api.model.TrailDefinition;
import io.github.neoramm.deltapets.api.model.VisualDefinition;
import io.github.neoramm.deltapets.core.config.YamlStreamReader.YamlMap;
import io.github.neoramm.deltapets.core.model.CorePetSpecies;
import io.github.neoramm.triggerengine.core.config.ConfigNode;
import io.github.neoramm.triggerengine.core.config.NodeKind;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * Selective pet catalog loader that skips disabled module YAML sections without parsing or allocating them.
 */
public final class PetCatalogLoader {

    private static final Set<String> REACTIVE_NODE_KEYS = Set.of("placeholders", "triggers");
    private static final Set<String> COMBAT_RPG_SUBKEYS = Set.of("base-stats", "default-behavior", "revive", "signals");

    private final Function<SpeciesDefinition, PetSpecies> speciesFactory;

    /**
     * Creates a catalog loader instantiating default sparse-extension pet species objects.
     */
    public PetCatalogLoader() {
        this(CorePetSpecies::new);
    }

    /**
     * Creates a catalog loader using a custom species factory to wrap parsed core definitions.
     */
    public PetCatalogLoader(final @NotNull Function<SpeciesDefinition, PetSpecies> speciesFactory) {
        this.speciesFactory = Objects.requireNonNull(speciesFactory, "speciesFactory");
    }

    /**
     * Loads every pet YAML file in {@code petsDirectory}, gating optional sections against {@code modules}.
     */
    public @NotNull Catalog loadDirectory(
            final @NotNull Path petsDirectory,
            final @NotNull ModulesConfig modules
    ) {
        Objects.requireNonNull(petsDirectory, "petsDirectory");
        Objects.requireNonNull(modules, "modules");
        if (!Files.exists(petsDirectory)) return Catalog.EMPTY;
        if (!Files.isDirectory(petsDirectory)) {
            throw new IllegalArgumentException("petsDirectory must be a directory: " + petsDirectory);
        }

        final List<Path> files = YamlStreamReader.collectYamlFiles(petsDirectory, "pet catalog");
        if (files.isEmpty()) return Catalog.EMPTY;

        final Map<String, LoadedPet> byId = new LinkedHashMap<>(files.size() * 2);
        final Map<String, PetSpecies> speciesById = new LinkedHashMap<>(files.size() * 2);
        for (int i = 0; i < files.size(); i++) {
            final LoadedPet loaded = loadFile(files.get(i), modules);
            final String id = loaded.species().id();
            if (byId.putIfAbsent(id, loaded) != null) {
                throw new IllegalArgumentException("Duplicate pet species identifier '" + id + "' in " + files.get(i));
            }
            speciesById.put(id, loaded.species());
        }
        return new Catalog(Collections.unmodifiableMap(byId), Collections.unmodifiableMap(speciesById));
    }

    /**
     * Loads and parses a single pet YAML file while skipping disabled module sections.
     */
    public @NotNull LoadedPet loadFile(final @NotNull Path file, final @NotNull ModulesConfig modules) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(modules, "modules");
        final String name = file.getFileName().toString();
        try (final Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return parse(name, reader, modules);
        } catch (final IOException e) {
            throw new UncheckedIOException("Failed to read pet file " + file, e);
        }
    }

    /**
     * Parses a pet definition from YAML text while omitting disabled module sections before construction.
     */
    public @NotNull LoadedPet parse(
            final @NotNull String sourceName,
            final @NotNull String yaml,
            final @NotNull ModulesConfig modules
    ) {
        Objects.requireNonNull(yaml, "yaml");
        return parse(sourceName, new StringReader(yaml), modules);
    }

    /**
     * Parses a pet definition from a character reader while omitting disabled module sections.
     */
    public @NotNull LoadedPet parse(
            final @NotNull String sourceName,
            final @NotNull Reader reader,
            final @NotNull ModulesConfig modules
    ) {
        Objects.requireNonNull(sourceName, "sourceName");
        Objects.requireNonNull(reader, "reader");
        Objects.requireNonNull(modules, "modules");

        final boolean reactiveEnabled = modules.hasAnyReactiveModule();
        final boolean levellingEnabled = modules.isModuleEnabled(ModulesConfig.FEATURE_RPG_PROGRESSION);
        final boolean combatEnabled = modules.isModuleEnabled(ModulesConfig.FEATURE_RPG_COMBAT);
        final boolean backpackEnabled = modules.isModuleEnabled(ModulesConfig.FEATURE_BACKPACK_PICKUP);
        final boolean careEnabled = modules.isModuleEnabled(ModulesConfig.FEATURE_CARE_MISSIONS);
        final boolean economyEnabled = modules.isModuleEnabled(ModulesConfig.FEATURE_ECONOMY_SHOP)
                || modules.isModuleEnabled(ModulesConfig.FEATURE_SIMULATOR_PRISON);
        final boolean cosmeticsEnabled = modules.isModuleEnabled(ModulesConfig.FEATURE_COSMETICS_ACTIONS);

        final Set<String> skipped = new LinkedHashSet<>();
        final Map<String, ConfigNode> capturedNodes = reactiveEnabled ? new LinkedHashMap<>(4) : null;

        final YamlMap root = YamlStreamReader.parseSelectiveMap(
                sourceName,
                reader,
                (final String ignored, final String key) -> shouldParseTopSection(
                        key,
                        levellingEnabled,
                        combatEnabled || backpackEnabled || careEnabled,
                        economyEnabled,
                        reactiveEnabled
                ),
                (final String parent, final String key) -> shouldParseNestedSection(
                        parent,
                        key,
                        combatEnabled,
                        backpackEnabled,
                        careEnabled,
                        cosmeticsEnabled
                ),
                skipped,
                reactiveEnabled ? REACTIVE_NODE_KEYS : null,
                capturedNodes
        );

        final String fallbackId = YamlStreamReader.stripYamlExtension(sourceName);
        final String id = blankToNull(root.optionalString("id"));
        final String resolvedId = id != null ? id : fallbackId;
        if (resolvedId.isBlank()) throw new IllegalArgumentException("Pet id must not be blank in " + sourceName);

        final SpeciesDefinition definition = new SpeciesDefinition(
                resolvedId,
                root.string("display-name", resolvedId),
                root.string("category", "general"),
                root.enumValue("archetype", PetArchetype.class, PetArchetype.COSMETIC),
                root.string("default-rarity", PetRarity.COMMON),
                blankToNull(root.optionalString("permission")),
                root.bool("tradeable", true),
                parseRender(root.sectionOrEmpty("render")),
                parseVisuals(root.sectionOrEmpty("visuals"))
        );

        final PetSpecies species = Objects.requireNonNull(
                speciesFactory.apply(definition),
                "speciesFactory must not return null"
        );
        final Map<String, Object> moduleSections = collectEnabledSections(root);
        final ConfigNode placeholdersNode = capturedNodes == null
                ? null
                : normalizeReactiveNode(capturedNodes.get("placeholders"));
        final ConfigNode triggersNode = capturedNodes == null
                ? null
                : normalizeReactiveNode(capturedNodes.get("triggers"));

        return new LoadedPet(species, moduleSections, placeholdersNode, triggersNode, skipped);
    }

    private static @Nullable ConfigNode normalizeReactiveNode(final @Nullable ConfigNode node) {
        if (node == null || node.kind() == NodeKind.EMPTY) return null;
        if (node.kind() == NodeKind.MAP && node.keys().isEmpty()) return null;
        if (node.kind() == NodeKind.LIST && node.elements().isEmpty()) return null;
        return node;
    }

    private static boolean shouldParseTopSection(
            final String key,
            final boolean levellingEnabled,
            final boolean anyRpgEnabled,
            final boolean economyEnabled,
            final boolean reactiveEnabled
    ) {
        return switch (key) {
            case "levelling" -> levellingEnabled;
            case "rpg" -> anyRpgEnabled;
            case "economy" -> economyEnabled;
            case "placeholders", "triggers" -> reactiveEnabled;
            default -> true;
        };
    }

    private static boolean shouldParseNestedSection(
            final String parent,
            final String key,
            final boolean combatEnabled,
            final boolean backpackEnabled,
            final boolean careEnabled,
            final boolean cosmeticsEnabled
    ) {
        if ("rpg".equals(parent)) {
            if ("care".equals(key)) return careEnabled;
            if ("backpack-rows".equals(key)) return backpackEnabled;
            if (COMBAT_RPG_SUBKEYS.contains(key)) return combatEnabled;
            return combatEnabled;
        }
        if ("render".equals(parent) && "interactions".equals(key)) {
            return cosmeticsEnabled || careEnabled;
        }
        return true;
    }

    private static Map<String, Object> collectEnabledSections(final YamlMap root) {
        Map<String, Object> collected = null;
        collected = addRawSectionIfPresent(collected, root, "levelling");
        collected = addRawSectionIfPresent(collected, root, "rpg");
        collected = addRawSectionIfPresent(collected, root, "economy");
        final YamlMap render = root.section("render");
        if (render != null && render.contains("interactions")) {
            if (collected == null) collected = new LinkedHashMap<>(4);
            collected.put("render.interactions", YamlMap.unwrapRawMap(render.sectionOrEmpty("interactions")));
        }
        return collected == null ? Map.of() : Collections.unmodifiableMap(collected);
    }

    private static @Nullable Map<String, Object> addRawSectionIfPresent(
            @Nullable Map<String, Object> target,
            final YamlMap root,
            final String key
    ) {
        if (!root.contains(key)) return target;
        final YamlMap section = root.sectionOrEmpty(key);
        if (section.isEmpty()) return target;
        if (target == null) target = new LinkedHashMap<>(4);
        target.put(key, YamlMap.unwrapRawMap(section));
        return target;
    }

    private static RenderDefinition parseRender(final YamlMap render) {
        final PetRenderBackend backend = render.enumValue(
                "backend",
                PetRenderBackend.class,
                PetRenderBackend.PACKET_DISPLAY
        );
        final String modelId = blankToNull(render.optionalString("model-id"));
        final String customAssetId = blankToNull(render.optionalString("custom-asset-id"));
        final EntityAppearanceData appearance = render.contains("appearance")
                ? parseAppearance(render.sectionOrEmpty("appearance"))
                : null;
        final Map<String, String> stateAnimations = parseStringMap(render.sectionOrEmpty("animations"));
        final PhysicsDefinition physics = parsePhysics(render.sectionOrEmpty("physics"));
        final BedrockFallbackDefinition bedrockFallback = render.contains("bedrock-fallback")
                ? parseBedrockFallback(render.sectionOrEmpty("bedrock-fallback"))
                : null;
        return new RenderDefinition(
                backend,
                modelId,
                customAssetId,
                appearance,
                stateAnimations,
                physics,
                bedrockFallback
        );
    }

    private static EntityAppearanceData parseAppearance(final YamlMap map) {
        final String entityType = firstNonBlank(
                map.optionalString("entity-type"),
                map.optionalString("entity"),
                "minecraft:armor_stand"
        );
        final boolean baby = map.bool("baby", false);
        final float scale = map.floatValue("scale", 1.0f);
        final String skullTexture = firstNonBlankOrNull(
                map.optionalString("skull-texture"),
                map.optionalString("texture")
        );
        final String blockMaterial = blankToNull(map.optionalString("block-material"));
        final Integer customModelData = map.optionalInt("custom-model-data");
        final String itemModel = blankToNull(map.optionalString("item-model"));
        final Map<String, String> properties = parseStringMap(map.sectionOrEmpty("properties"));
        return new EntityAppearanceData(
                entityType,
                baby,
                scale,
                skullTexture,
                blockMaterial,
                customModelData,
                itemModel,
                properties
        );
    }

    private static PhysicsDefinition parsePhysics(final YamlMap map) {
        final PetMovementMode defaultMode = map.enumValue(
                "movement-mode",
                PetMovementMode.class,
                PetMovementMode.GROUND
        );
        final List<String> rawModes = map.stringList("allowed-movement-modes");
        final Set<PetMovementMode> allowedModes;
        if (rawModes.isEmpty()) {
            allowedModes = EnumSet.of(defaultMode);
        } else {
            final EnumSet<PetMovementMode> parsed = EnumSet.noneOf(PetMovementMode.class);
            for (int i = 0; i < rawModes.size(); i++) {
                parsed.add(YamlMap.parseEnum(PetMovementMode.class, rawModes.get(i), "allowed-movement-modes"));
            }
            allowedModes = parsed;
        }
        return new PhysicsDefinition(
                defaultMode,
                allowedModes,
                map.doubleValue("hover-height", 0.5),
                map.doubleValue("follow-distance", 2.0),
                map.doubleValue("teleport-distance", 24.0),
                map.bool("mountable", false),
                map.bool("flying-mount", false),
                map.doubleValue("walk-speed", 0.3),
                map.doubleValue("fly-speed", 0.4),
                map.doubleValue("jump-strength", 0.6),
                map.bool("hat-allowed", false),
                map.bool("flip-allowed", true),
                map.bool("silent", false),
                map.bool("glow", false)
        );
    }

    private static BedrockFallbackDefinition parseBedrockFallback(final YamlMap map) {
        final PetRenderBackend backend = map.enumValue(
                "backend",
                PetRenderBackend.class,
                PetRenderBackend.PACKET_VANILLA
        );
        final String entityType = firstNonBlank(
                map.optionalString("entity-type"),
                map.optionalString("entity"),
                "WOLF"
        );
        final float scale = map.floatValue("scale", 1.0f);
        return new BedrockFallbackDefinition(backend, entityType, scale);
    }

    private static VisualDefinition parseVisuals(final YamlMap map) {
        final String guiIconId;
        final String skullTexture;
        final Object rawIcon = map.raw("gui-icon");
        if (rawIcon instanceof final YamlMap iconMap) {
            guiIconId = firstNonBlank(
                    iconMap.optionalString("material"),
                    iconMap.optionalString("id"),
                    "PLAYER_HEAD"
            );
            skullTexture = firstNonBlankOrNull(
                    iconMap.optionalString("texture"),
                    map.optionalString("skull-texture")
            );
        } else {
            guiIconId = firstNonBlank(map.optionalString("gui-icon"), "PLAYER_HEAD");
            skullTexture = blankToNull(map.optionalString("skull-texture"));
        }
        final TrailDefinition trail = map.contains("trail") ? parseTrail(map.sectionOrEmpty("trail")) : null;
        final HologramDefinition hologram = parseHologram(map.sectionOrEmpty("hologram"));
        final Map<String, SkinDefinition> skins = parseSkins(map.sectionOrEmpty("skins"));
        return new VisualDefinition(guiIconId, skullTexture, trail, hologram, skins);
    }

    private static TrailDefinition parseTrail(final YamlMap map) {
        final String particle = firstNonBlank(
                map.optionalString("particle"),
                map.optionalString("type"),
                "FLAME"
        );
        final int count = map.intValue("count", 1);
        final List<Double> offset = map.doubleList("offset");
        final double offsetX = !offset.isEmpty() ? offset.getFirst() : map.doubleValue("offset-x", 0.0);
        final double offsetY = offset.size() > 1 ? offset.get(1) : map.doubleValue("offset-y", 0.0);
        final double offsetZ = offset.size() > 2 ? offset.get(2) : map.doubleValue("offset-z", 0.0);
        final double speed = map.doubleValue("speed", 0.0);
        final String dustColor = firstNonBlankOrNull(
                map.optionalString("dust-color"),
                map.optionalString("color")
        );
        return new TrailDefinition(particle, count, offsetX, offsetY, offsetZ, speed, dustColor);
    }

    private static HologramDefinition parseHologram(final YamlMap map) {
        final boolean enabled = map.bool("enabled", false);
        final double yOffset = map.doubleValue("y-offset", 0.4);
        final List<String> lines = map.stringList("lines");
        return new HologramDefinition(enabled, yOffset, lines);
    }

    private static Map<String, SkinDefinition> parseSkins(final YamlMap skinsSection) {
        if (skinsSection.isEmpty()) return Map.of();
        final Map<String, SkinDefinition> skins = new LinkedHashMap<>(skinsSection.rawMap().size() * 2);
        for (final String skinId : skinsSection.rawMap().keySet()) {
            final YamlMap entry = skinsSection.sectionOrEmpty(skinId);
            final String displayName = entry.string("display-name", skinId);
            final String permission = blankToNull(entry.optionalString("permission"));
            final String modelId = blankToNull(entry.optionalString("model-id"));
            final EntityAppearanceData appearance = entry.contains("appearance")
                    ? parseAppearance(entry.sectionOrEmpty("appearance"))
                    : null;
            final TrailDefinition trail;
            if (entry.contains("trail")) {
                trail = parseTrail(entry.sectionOrEmpty("trail"));
            } else {
                final String trailParticle = blankToNull(entry.optionalString("trail-particle"));
                trail = trailParticle == null ? null : new TrailDefinition(trailParticle, 1, 0.0, 0.0, 0.0, 0.0, null);
            }
            skins.put(skinId, new SkinDefinition(skinId, displayName, permission, modelId, appearance, trail));
        }
        return skins;
    }

    private static Map<String, String> parseStringMap(final YamlMap map) {
        if (map.isEmpty()) return Map.of();
        final Map<String, String> out = new LinkedHashMap<>(map.rawMap().size() * 2);
        for (final String key : map.rawMap().keySet()) {
            final String val = map.optionalString(key);
            if (val != null) out.put(key, val);
        }
        return out;
    }

    private static @Nullable String blankToNull(final @Nullable String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private static String firstNonBlank(final @Nullable String a, final String fallback) {
        return a != null && !a.isBlank() ? a : fallback;
    }

    private static String firstNonBlank(final @Nullable String a, final @Nullable String b, final String fallback) {
        if (a != null && !a.isBlank()) return a;
        if (b != null && !b.isBlank()) return b;
        return fallback;
    }

    private static @Nullable String firstNonBlankOrNull(final @Nullable String a, final @Nullable String b) {
        if (a != null && !a.isBlank()) return a;
        if (b != null && !b.isBlank()) return b;
        return null;
    }

    /**
     * Immutable core species catalog fields extracted from a pet YAML file.
     */
    public record SpeciesDefinition(
            @NotNull String id,
            @NotNull String displayName,
            @NotNull String category,
            @NotNull PetArchetype defaultArchetype,
            @NotNull String defaultRarityId,
            @Nullable String permission,
            boolean tradeable,
            @NotNull RenderDefinition render,
            @NotNull VisualDefinition visuals
    ) {

        /**
         * Validates non-blank core identifiers and non-null rendering and visual definitions.
         */
        public SpeciesDefinition {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(displayName, "displayName");
            Objects.requireNonNull(category, "category");
            Objects.requireNonNull(defaultArchetype, "defaultArchetype");
            Objects.requireNonNull(defaultRarityId, "defaultRarityId");
            Objects.requireNonNull(render, "render");
            Objects.requireNonNull(visuals, "visuals");
            if (id.isBlank()) throw new IllegalArgumentException("id must not be blank");
            if (category.isBlank()) throw new IllegalArgumentException("category must not be blank");
            if (defaultRarityId.isBlank()) throw new IllegalArgumentException("defaultRarityId must not be blank");
        }
    }

    /**
     * Result of selectively parsing a pet YAML file, holding the species and active module payloads.
     */
    public record LoadedPet(
            @NotNull PetSpecies species,
            @NotNull @Unmodifiable Map<String, Object> moduleSections,
            @Nullable ConfigNode placeholdersNode,
            @Nullable ConfigNode triggersNode,
            @NotNull @Unmodifiable Set<String> skippedSections
    ) {

        /**
         * Validates non-null species and creates defensive snapshots of section collections.
         */
        public LoadedPet {
            Objects.requireNonNull(species, "species");
            Objects.requireNonNull(moduleSections, "moduleSections");
            Objects.requireNonNull(skippedSections, "skippedSections");
            moduleSections = Map.copyOf(moduleSections);
            skippedSections = Set.copyOf(skippedSections);
        }
    }

    /**
     * Immutable collection of selectively loaded pet species indexed for O(1) lookup by identifier.
     */
    public static final class Catalog {

        /**
         * Empty pet catalog containing zero species entries.
         */
        public static final Catalog EMPTY = new Catalog(Map.of(), Map.of());

        private final Map<String, LoadedPet> entries;
        private final Map<String, PetSpecies> species;

        private Catalog(final Map<String, LoadedPet> entries, final Map<String, PetSpecies> species) {
            this.entries = entries;
            this.species = species;
        }

        /**
         * Builds an immutable catalog indexed by species identifier from the given loaded entries.
         */
        public static @NotNull Catalog of(final @NotNull Collection<LoadedPet> entries) {
            Objects.requireNonNull(entries, "entries");
            if (entries.isEmpty()) return EMPTY;
            final Map<String, LoadedPet> byId = new LinkedHashMap<>(entries.size() * 2);
            final Map<String, PetSpecies> speciesById = new LinkedHashMap<>(entries.size() * 2);
            for (final LoadedPet entry : entries) {
                Objects.requireNonNull(entry, "entry");
                final String id = entry.species().id();
                if (byId.putIfAbsent(id, entry) != null) {
                    throw new IllegalArgumentException("Duplicate pet species identifier: " + id);
                }
                speciesById.put(id, entry.species());
            }
            return new Catalog(Collections.unmodifiableMap(byId), Collections.unmodifiableMap(speciesById));
        }

        /**
         * Finds a loaded pet species by identifier in O(1) time, or returns {@code null} if unknown.
         */
        public @Nullable PetSpecies find(final @NotNull String speciesId) {
            Objects.requireNonNull(speciesId, "speciesId");
            return species.get(speciesId);
        }

        /**
         * Retrieves the full selective loading entry for {@code speciesId}, or {@code null} if unknown.
         */
        public @Nullable LoadedPet entry(final @NotNull String speciesId) {
            Objects.requireNonNull(speciesId, "speciesId");
            return entries.get(speciesId);
        }

        /**
         * Returns an unmodifiable view of all loaded pet species definitions.
         */
        public @NotNull @Unmodifiable Collection<PetSpecies> allSpecies() {
            return species.values();
        }

        /**
         * Returns an unmodifiable view of all loaded pet catalog entries.
         */
        public @NotNull @Unmodifiable Collection<LoadedPet> entries() {
            return entries.values();
        }

        /**
         * Returns the number of loaded pet species in this catalog.
         */
        public int size() {
            return species.size();
        }
    }
}
