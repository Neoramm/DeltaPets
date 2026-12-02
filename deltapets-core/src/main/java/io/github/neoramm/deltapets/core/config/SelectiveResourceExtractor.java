package io.github.neoramm.deltapets.core.config;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * Selectively writes default configuration resources to disk only for core files and enabled feature modules.
 */
public final class SelectiveResourceExtractor {

  /**
   * Core configuration files always extracted regardless of optional feature module toggles.
   */
  public static final List<String> CORE_RESOURCES = List.of(
    "config.yml",
    "modules.yml",
    "database.yml",
    "rendering.yml",
    "worlds.yml",
    "rarities.yml",
    "lang/en_US.yml"
  );

  /**
   * Mapping from feature module identifiers to the default configuration files owned by each module.
   */
  public static final Map<String, List<String>> MODULE_RESOURCES = createModuleResources();

  private SelectiveResourceExtractor() {
  }

  /**
   * Extracts a single resource into {@code dataDirectory} when absent on disk, returning {@code true} if written.
   */
  public static boolean extractIfMissing(
    final @NotNull Path dataDirectory,
    final @NotNull String relativePath,
    final @NotNull Function<String, @Nullable InputStream> resourceOpener
  ) {
    Objects.requireNonNull(dataDirectory, "dataDirectory");
    Objects.requireNonNull(relativePath, "relativePath");
    Objects.requireNonNull(resourceOpener, "resourceOpener");
    if (relativePath.isBlank()) throw new IllegalArgumentException("relativePath must not be blank");
    return extractSingle(dataDirectory, relativePath, resourceOpener);
  }

  /**
   * Extracts missing core and enabled-module resources into {@code dataDirectory}, skipping disabled modules.
   */
  public static @NotNull @Unmodifiable Set<String> extractDefaults(
    final @NotNull Path dataDirectory,
    final @NotNull ModulesConfig modules,
    final @NotNull Function<String, @Nullable InputStream> resourceOpener
  ) {
    return extractDefaults(dataDirectory, modules, resourceOpener, List.of());
  }

  /**
   * Extracts missing core, extra core, and enabled-module resources while creating zero files for disabled modules.
   */
  public static @NotNull @Unmodifiable Set<String> extractDefaults(
    final @NotNull Path dataDirectory,
    final @NotNull ModulesConfig modules,
    final @NotNull Function<String, @Nullable InputStream> resourceOpener,
    final @NotNull List<String> extraCoreResources
  ) {
    Objects.requireNonNull(dataDirectory, "dataDirectory");
    Objects.requireNonNull(modules, "modules");
    Objects.requireNonNull(resourceOpener, "resourceOpener");
    Objects.requireNonNull(extraCoreResources, "extraCoreResources");

    final Set<String> extracted = new LinkedHashSet<>();
    extractList(dataDirectory, CORE_RESOURCES, resourceOpener, extracted);
    extractList(dataDirectory, extraCoreResources, resourceOpener, extracted);
    for (final Map.Entry<String, List<String>> entry : MODULE_RESOURCES.entrySet()) {
      if (!modules.isModuleEnabled(entry.getKey())) continue;
      extractList(dataDirectory, entry.getValue(), resourceOpener, extracted);
    }
    return Collections.unmodifiableSet(extracted);
  }

  private static void extractList(
    final Path dataDirectory,
    final List<String> resourcePaths,
    final Function<String, @Nullable InputStream> resourceOpener,
    final Set<String> extracted
  ) {
    for (int i = 0; i < resourcePaths.size(); i++) {
      final String relativePath = resourcePaths.get(i);
      if (extractSingle(dataDirectory, relativePath, resourceOpener)) extracted.add(relativePath);
    }
  }

  private static boolean extractSingle(
    final Path dataDirectory,
    final String relativePath,
    final Function<String, @Nullable InputStream> resourceOpener
  ) {
    final Path destination = dataDirectory.resolve(relativePath).normalize();
    if (!destination.startsWith(dataDirectory.normalize())) {
      throw new IllegalArgumentException("Resource path escapes dataDirectory: " + relativePath);
    }
    if (Files.exists(destination)) return false;
    try (final InputStream stream = resourceOpener.apply(relativePath)) {
      if (stream == null) return false;
      final Path parent = destination.getParent();
      if (parent != null) Files.createDirectories(parent);
      Files.copy(stream, destination);
      return true;
    } catch (final IOException e) {
      throw new UncheckedIOException("Failed to extract resource " + relativePath, e);
    }
  }

  private static Map<String, List<String>> createModuleResources() {
    final Map<String, List<String>> map = new LinkedHashMap<>();
    map.put(ModulesConfig.FEATURE_COSMETICS_ACTIONS, List.of("animations.yml"));
    map.put(ModulesConfig.FEATURE_CARE_MISSIONS, List.of("care.yml", "items/food.yml"));
    map.put(ModulesConfig.FEATURE_RPG_PROGRESSION, List.of("skilltrees/default.yml"));
    map.put(ModulesConfig.FEATURE_RPG_COMBAT, List.of("abilities/default.yml"));
    map.put(ModulesConfig.FEATURE_ECONOMY_SHOP, List.of("economy.yml"));
    map.put(ModulesConfig.FEATURE_GACHA_BREEDING, List.of("gacha/default.yml"));
    map.put(ModulesConfig.FEATURE_SIMULATOR_PRISON, List.of("presets.yml", "items/simulator.yml"));
    map.put(ModulesConfig.FEATURE_SKYBLOCK_SUITE, List.of("autopet.yml", "items/held.yml"));
    return Collections.unmodifiableMap(map);
  }
}
