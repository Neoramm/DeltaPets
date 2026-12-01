package io.github.neoramm.deltapets.api.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Cosmetic override applied to a pet's model, entity appearance, or particle trail.
 */
public record SkinDefinition(
  @NotNull String id,
  @NotNull String displayName,
  @Nullable String permission,
  @Nullable String modelId,
  @Nullable EntityAppearanceData appearance,
  @Nullable TrailDefinition trail
) {

  /**
   * Validates that the skin identifier is non-blank and the display name is non-null.
   */
  public SkinDefinition {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(displayName, "displayName");
    if (id.isBlank()) throw new IllegalArgumentException("id must not be blank");
  }
}
