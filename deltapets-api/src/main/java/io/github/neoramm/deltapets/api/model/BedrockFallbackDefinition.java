package io.github.neoramm.deltapets.api.model;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Simplified render configuration substituted for Bedrock Edition clients.
 */
public record BedrockFallbackDefinition(
  @NotNull PetRenderBackend backend,
  @NotNull String entityTypeKey,
  float scale
) {

  /**
   * Validates the fallback backend, entity type key, and positive render scale.
   */
  public BedrockFallbackDefinition {
    Objects.requireNonNull(backend, "backend");
    Objects.requireNonNull(entityTypeKey, "entityTypeKey");
    if (entityTypeKey.isBlank()) throw new IllegalArgumentException("entityTypeKey must not be blank");
    if (!Float.isFinite(scale) || scale <= 0.0f) {
      throw new IllegalArgumentException("scale must be finite and > 0");
    }
  }
}
