package io.github.neoramm.deltapets.api.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.util.Map;
import java.util.Objects;

/**
 * Visual descriptor for packet-based or vanilla entity pet appearances.
 */
public record EntityAppearanceData(
  @NotNull String entityTypeKey,
  boolean baby,
  float scale,
  @Nullable String skullTexture,
  @Nullable String blockMaterial,
  @Nullable Integer customModelData,
  @Nullable String itemModelKey,
  @NotNull @Unmodifiable Map<String, String> properties
) {

  /**
   * Validates entity type key, positive scale, and snapshots the property map.
   */
  public EntityAppearanceData {
    Objects.requireNonNull(entityTypeKey, "entityTypeKey");
    Objects.requireNonNull(properties, "properties");
    if (entityTypeKey.isBlank()) throw new IllegalArgumentException("entityTypeKey must not be blank");
    if (!Float.isFinite(scale) || scale <= 0.0f) {
      throw new IllegalArgumentException("scale must be finite and > 0");
    }
    properties = Map.copyOf(properties);
  }
}
