package io.github.neoramm.deltapets.api.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Particle emitter configuration rendered behind or around a pet.
 */
public record TrailDefinition(
  @NotNull String particleKey,
  int count,
  double offsetX,
  double offsetY,
  double offsetZ,
  double speed,
  @Nullable String dustHexColor
) {

  /**
   * Validates particle key, non-negative particle count, and non-negative emission speed.
   */
  public TrailDefinition {
    Objects.requireNonNull(particleKey, "particleKey");
    if (particleKey.isBlank()) throw new IllegalArgumentException("particleKey must not be blank");
    if (count < 0) throw new IllegalArgumentException("count must be >= 0");
    if (!Double.isFinite(offsetX) || !Double.isFinite(offsetY) || !Double.isFinite(offsetZ)) {
      throw new IllegalArgumentException("offsets must be finite");
    }
    if (!Double.isFinite(speed) || speed < 0.0) {
      throw new IllegalArgumentException("speed must be finite and >= 0.0");
    }
  }
}
