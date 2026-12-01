package io.github.neoramm.deltapets.api.animation;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Timed animation step for a single actor within a synchronized choreography sequence.
 */
public record ActorAnimationStep(
  @NotNull AnimationRequest request,
  int delayTicks,
  @Nullable String fallback
) {

  /**
   * Validates that the animation step has a non-null request and non-negative delay.
   */
  public ActorAnimationStep {
    Objects.requireNonNull(request, "request");
    if (delayTicks < 0) throw new IllegalArgumentException("delayTicks must be >= 0");
  }
}
