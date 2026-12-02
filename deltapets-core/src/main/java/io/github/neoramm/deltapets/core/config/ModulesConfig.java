package io.github.neoramm.deltapets.core.config;

import io.github.neoramm.deltapets.core.config.YamlStreamReader.YamlMap;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.io.Reader;
import java.io.StringReader;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Selective module and hook activation configuration loaded from {@code modules.yml}.
 */
public record ModulesConfig(
        @NotNull Profile profile,
        @NotNull @Unmodifiable Map<String, Boolean> modules,
        @NotNull @Unmodifiable Map<String, HookMode> hooks
) {

    /**
     * Module identifier for the packet-based pet rendering engine.
     */
    public static final String RENDER_PACKETS = "render-packets";

    /**
     * Module identifier for physical living entity rendering.
     */
    public static final String RENDER_PHYSICAL = "render-physical";

    /**
     * Module identifier for Bedrock Floodgate/Geyser fallback rendering.
     */
    public static final String RENDER_BEDROCK = "render-bedrock";

    /**
     * Module identifier for cross-server proxy synchronization.
     */
    public static final String VELOCITY_SYNC = "velocity-sync";

    /**
     * Module identifier for cosmetic interactions, mounts, skins, and animations.
     */
    public static final String FEATURE_COSMETICS_ACTIONS = "feature-cosmetics-actions";

    /**
     * Module identifier for Tamagotchi care metrics, pet food, and missions.
     */
    public static final String FEATURE_CARE_MISSIONS = "feature-care-missions";

    /**
     * Module identifier for portable pet backpacks and item/XP pickup.
     */
    public static final String FEATURE_BACKPACK_PICKUP = "feature-backpack-pickup";

    /**
     * Module identifier for capture, XP curves, skilltrees, and evolution.
     */
    public static final String FEATURE_RPG_PROGRESSION = "feature-rpg-progression";

    /**
     * Module identifier for reactive triggers, RPG combat, and equipment.
     */
    public static final String FEATURE_RPG_COMBAT = "feature-rpg-combat";

    /**
     * Module identifier for 1v1 pet duels and wager arenas.
     */
    public static final String FEATURE_DUELS = "feature-duels";

    /**
     * Module identifier for pet shops, rentals, mystery boxes, and passive dividends.
     */
    public static final String FEATURE_ECONOMY_SHOP = "feature-economy-shop";

    /**
     * Module identifier for gacha incubators, fusion, breeding, and recycling bin.
     */
    public static final String FEATURE_GACHA_BREEDING = "feature-gacha-breeding";

    /**
     * Module identifier for multi-slot simulator presets, grades, runes, and prestige.
     */
    public static final String FEATURE_SIMULATOR_PRISON = "feature-simulator-prison";

    /**
     * Module identifier for auto-pet rules, pet sitter upgrades, pet score, and held items.
     */
    public static final String FEATURE_SKYBLOCK_SUITE = "feature-skyblock-suite";

    /**
     * Module identifier for in-game and web visual configuration editors.
     */
    public static final String FEATURE_EDITORS = "feature-editors";

    /**
     * Complete immutable set of built-in module identifiers recognized by {@code modules.yml}.
     */
    public static final Set<String> KNOWN_MODULES = Set.of(
            RENDER_PACKETS,
            RENDER_PHYSICAL,
            RENDER_BEDROCK,
            VELOCITY_SYNC,
            FEATURE_COSMETICS_ACTIONS,
            FEATURE_CARE_MISSIONS,
            FEATURE_BACKPACK_PICKUP,
            FEATURE_RPG_PROGRESSION,
            FEATURE_RPG_COMBAT,
            FEATURE_DUELS,
            FEATURE_ECONOMY_SHOP,
            FEATURE_GACHA_BREEDING,
            FEATURE_SIMULATOR_PRISON,
            FEATURE_SKYBLOCK_SUITE,
            FEATURE_EDITORS
    );

    private static final Set<String> REACTIVE_MODULES = Set.of(
            FEATURE_RPG_PROGRESSION,
            FEATURE_RPG_COMBAT,
            FEATURE_DUELS,
            FEATURE_SKYBLOCK_SUITE
    );

    /**
     * Validates profile, module toggles, and hook modes, creating immutable snapshot maps.
     */
    public ModulesConfig {
        Objects.requireNonNull(profile, "profile");
        Objects.requireNonNull(modules, "modules");
        Objects.requireNonNull(hooks, "hooks");
        for (final String key : modules.keySet()) {
            if (key.isBlank()) throw new IllegalArgumentException("modules keys must not be blank");
        }
        for (final String key : hooks.keySet()) {
            if (key.isBlank()) throw new IllegalArgumentException("hooks keys must not be blank");
        }
        modules = Map.copyOf(modules);
        hooks = Map.copyOf(hooks);
    }

    /**
     * Returns the default configuration with packet rendering active and optional features disabled.
     */
    public static @NotNull ModulesConfig defaults() {
        return new ModulesConfig(Profile.CUSTOM, Map.of(RENDER_PACKETS, true), Map.of());
    }

    /**
     * Loads and validates {@code modules.yml} from the given filesystem path.
     */
    public static @NotNull ModulesConfig load(final @NotNull Path file) {
        return fromMap(YamlStreamReader.loadFile(file));
    }

    /**
     * Parses and validates {@code modules.yml} content from a character reader.
     */
    public static @NotNull ModulesConfig parse(final @NotNull Reader reader) {
        return fromMap(YamlStreamReader.parseMap("modules.yml", reader));
    }

    /**
     * Parses and validates {@code modules.yml} content from a YAML string.
     */
    public static @NotNull ModulesConfig parse(final @NotNull String yaml) {
        Objects.requireNonNull(yaml, "yaml");
        return parse(new StringReader(yaml));
    }

    /**
     * Checks whether the specified module identifier is enabled under the active profile or overrides.
     */
    public boolean isModuleEnabled(final @NotNull String moduleId) {
        Objects.requireNonNull(moduleId, "moduleId");
        if (profile != Profile.CUSTOM) return profile.defaultModules().contains(moduleId);
        return Boolean.TRUE.equals(modules.get(moduleId));
    }

    /**
     * Returns an immutable set containing the identifiers of every currently enabled module.
     */
    public @NotNull @Unmodifiable Set<String> enabledModules() {
        if (profile != Profile.CUSTOM) return profile.defaultModules();
        if (modules.isEmpty()) return Set.of();
        final Set<String> enabled = new LinkedHashSet<>();
        for (final Map.Entry<String, Boolean> entry : modules.entrySet()) {
            if (Boolean.TRUE.equals(entry.getValue())) enabled.add(entry.getKey());
        }
        return Collections.unmodifiableSet(enabled);
    }

    /**
     * Returns the configured activation mode for {@code hookId}, defaulting to {@link HookMode#AUTO}.
     */
    public @NotNull HookMode hookMode(final @NotNull String hookId) {
        Objects.requireNonNull(hookId, "hookId");
        final HookMode mode = hooks.get(hookId);
        return mode == null ? HookMode.AUTO : mode;
    }

    /**
     * Checks whether any enabled module requires reactive trigger compilation or evaluation.
     */
    public boolean hasAnyReactiveModule() {
        for (final String reactiveId : REACTIVE_MODULES) {
            if (isModuleEnabled(reactiveId)) return true;
        }
        return false;
    }

    private static ModulesConfig fromMap(final YamlMap root) {
        final String rawProfile = root.optionalString("profile");
        final Profile profile = rawProfile == null ? Profile.CUSTOM : Profile.parse(rawProfile);

        final YamlMap modulesSection = root.sectionOrEmpty("modules");
        final Map<String, Boolean> parsedModules = new LinkedHashMap<>();
        for (final String key : modulesSection.rawMap().keySet()) {
            parsedModules.put(key, modulesSection.bool(key, false));
        }

        final YamlMap hooksSection = root.sectionOrEmpty("hooks");
        final Map<String, HookMode> parsedHooks = new LinkedHashMap<>();
        for (final String key : hooksSection.rawMap().keySet()) {
            final String value = hooksSection.requireNonBlankString(key);
            parsedHooks.put(key, HookMode.parse(value));
        }
        return new ModulesConfig(profile, parsedModules, parsedHooks);
    }

    /**
     * Preset deployment profiles selecting curated combinations of built-in modules.
     */
    public enum Profile {
        /**
         * Enables only the modules explicitly marked {@code true} in {@code modules:}.
         */
        CUSTOM("custom", Set.of()),
        /**
         * Preset for lobbies and cosmetic hubs with packet rendering, actions, shop, and editors.
         */
        COSMETIC_HUB("cosmetic-hub", Set.of(
                RENDER_PACKETS,
                FEATURE_COSMETICS_ACTIONS,
                FEATURE_ECONOMY_SHOP,
                FEATURE_EDITORS
        )),
        /**
         * Preset for survival RPG servers including physical pets, care, backpacks, combat, and duels.
         */
        SURVIVAL_RPG("survival-rpg", Set.of(
                RENDER_PACKETS,
                RENDER_PHYSICAL,
                FEATURE_COSMETICS_ACTIONS,
                FEATURE_CARE_MISSIONS,
                FEATURE_BACKPACK_PICKUP,
                FEATURE_RPG_PROGRESSION,
                FEATURE_RPG_COMBAT,
                FEATURE_DUELS,
                FEATURE_EDITORS
        )),
        /**
         * Preset for Skyblock/MMORPG networks with progression, combat, shop, gacha, and Skyblock suite.
         */
        SKYBLOCK_MMORPG("skyblock-mmorpg", Set.of(
                RENDER_PACKETS,
                FEATURE_COSMETICS_ACTIONS,
                FEATURE_RPG_PROGRESSION,
                FEATURE_RPG_COMBAT,
                FEATURE_ECONOMY_SHOP,
                FEATURE_GACHA_BREEDING,
                FEATURE_SKYBLOCK_SUITE,
                FEATURE_EDITORS
        )),
        /**
         * Preset for Prison/Simulator servers with shop, gacha, simulator boosts/presets, and editors.
         */
        PRISON_SIMULATOR("prison-simulator", Set.of(
                RENDER_PACKETS,
                FEATURE_ECONOMY_SHOP,
                FEATURE_GACHA_BREEDING,
                FEATURE_SIMULATOR_PRISON,
                FEATURE_EDITORS
        ));

        private final String id;
        private final Set<String> defaultModules;

        Profile(final String id, final Set<String> defaultModules) {
            this.id = id;
            this.defaultModules = defaultModules;
        }

        /**
         * Returns the canonical YAML identifier of this preset profile.
         */
        public @NotNull String id() {
            return id;
        }

        /**
         * Returns the immutable set of module identifiers enabled by default in this profile.
         */
        public @NotNull @Unmodifiable Set<String> defaultModules() {
            return defaultModules;
        }

        /**
         * Resolves a profile preset from its YAML identifier, throwing on unknown values.
         */
        public static @NotNull Profile parse(final @NotNull String raw) {
            Objects.requireNonNull(raw, "raw");
            final String normalized = raw.trim().toLowerCase(Locale.ROOT).replace('_', '-');
            for (final Profile candidate : values()) {
                if (candidate.id.equals(normalized)) return candidate;
            }
            throw new IllegalArgumentException("Unknown modules profile: " + raw);
        }
    }

    /**
     * External plugin integration activation policy declared in {@code modules.yml}.
     */
    public enum HookMode {
        /**
         * Loads the hook only when the external plugin exists and an active module requests it.
         */
        AUTO,
        /**
         * Forces initialization of the hook whenever the external plugin is present.
         */
        ENABLED,
        /**
         * Keeps the hook disabled regardless of external plugins present on the server.
         */
        DISABLED;

        /**
         * Parses a hook mode scalar such as {@code auto}, {@code true}, or {@code false}.
         */
        public static @NotNull HookMode parse(final @NotNull String raw) {
            Objects.requireNonNull(raw, "raw");
            return switch (raw.trim().toLowerCase(Locale.ROOT)) {
                case "auto" -> AUTO;
                case "true", "enabled", "yes", "on" -> ENABLED;
                case "false", "disabled", "no", "off" -> DISABLED;
                default -> throw new IllegalArgumentException("Invalid hook mode: " + raw);
            };
        }
    }
}
