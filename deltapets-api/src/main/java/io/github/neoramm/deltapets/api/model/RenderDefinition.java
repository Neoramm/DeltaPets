package io.github.neoramm.deltapets.api.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.util.Map;
import java.util.Objects;

/**
 * Complete rendering specification combining backend selection, animations, physics, and Bedrock fallback.
 */
public record RenderDefinition(
  @NotNull PetRenderBackend backend,
  @Nullable String modelId,
  @Nullable String customAssetId,
  @Nullable EntityAppearanceData appearance,
  @NotNull @Unmodifiable Map<String, String> stateAnimations,
  @NotNull PhysicsDefinition physics,
  @Nullable BedrockFallbackDefinition bedrockFallback
) {

  /**
   * Validates rendering backend and physics settings, creating an immutable animation map copy.
   */
  public RenderDefinition {
    Objects.requireNonNull(backend, "backend");
    Objects.requireNonNull(stateAnimations, "stateAnimations");
    Objects.requireNonNull(physics, "physics");
    stateAnimations = Map.copyOf(stateAnimations);
  }
}
