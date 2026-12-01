package io.github.neoramm.deltapets.api.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.util.Map;
import java.util.Objects;

/**
 * Cosmetic and UI presentation metadata for a pet species, including icons, holograms, and skins.
 */
public record VisualDefinition(
  @NotNull String guiIconId,
  @Nullable String skullTexture,
  @Nullable TrailDefinition defaultTrail,
  @NotNull HologramDefinition hologram,
  @NotNull @Unmodifiable Map<String, SkinDefinition> skins
) {

  /**
   * Validates icon and hologram metadata and creates an immutable copy of defined skins.
   */
  public VisualDefinition {
    Objects.requireNonNull(guiIconId, "guiIconId");
    Objects.requireNonNull(hologram, "hologram");
    Objects.requireNonNull(skins, "skins");
    if (guiIconId.isBlank()) throw new IllegalArgumentException("guiIconId must not be blank");
    skins = Map.copyOf(skins);
  }
}
