package io.github.neoramm.deltapets.api.animation;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Coordinated pet and player animation sequence with alignment, cooldown, and audiovisual cues.
 */
public record InteractionChoreography(
  @NotNull String id,
  boolean alignActors,
  double interactionDistance,
  long cooldownMillis,
  @Nullable ActorAnimationStep petStep,
  @Nullable ActorAnimationStep playerStep,
  @Nullable String particleKey,
  int particleCount,
  @Nullable String soundKey
) {

  /**
   * Validates choreography identifier and non-negative distance, cooldown, and particle count.
   */
  public InteractionChoreography {
    Objects.requireNonNull(id, "id");
    if (id.isBlank()) throw new IllegalArgumentException("id must not be blank");
    if (!Double.isFinite(interactionDistance) || interactionDistance < 0.0) {
      throw new IllegalArgumentException("interactionDistance must be finite and >= 0.0");
    }
    if (cooldownMillis < 0L) throw new IllegalArgumentException("cooldownMillis must be >= 0");
    if (particleCount < 0) throw new IllegalArgumentException("particleCount must be >= 0");
  }
}
