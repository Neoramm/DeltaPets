package io.github.neoramm.deltapets.api.render;

import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.BedrockFallbackDefinition;
import io.github.neoramm.deltapets.api.model.PetSpecies;
import io.github.neoramm.deltapets.api.model.VisibilityMode;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Immutable creation parameters supplied to a renderer factory when instantiating a pet renderer.
 */
public record RenderContext(
  @NotNull ActivePet pet,
  @NotNull PetSpecies species,
  @NotNull VisibilityMode visibility,
  @Nullable BedrockFallbackDefinition bedrockFallback
) {

  /**
   * Validates that the active pet, species definition, and visibility mode are non-null.
   */
  public RenderContext {
    Objects.requireNonNull(pet, "pet");
    Objects.requireNonNull(species, "species");
    Objects.requireNonNull(visibility, "visibility");
  }
}
