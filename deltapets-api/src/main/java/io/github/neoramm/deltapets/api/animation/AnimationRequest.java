package io.github.neoramm.deltapets.api.animation;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.UUID;

/**
 * Playback parameters describing an animation trigger for a pet or player actor.
 */
public record AnimationRequest(
  @NotNull String animation,
  @NotNull String mode,
  float speed,
  boolean override,
  @Nullable UUID onlyViewer,
  int startFrame,
  int endFrame
) {

  /**
   * Validates animation name, playback mode, positive speed, and frame boundaries.
   */
  public AnimationRequest {
    Objects.requireNonNull(animation, "animation");
    Objects.requireNonNull(mode, "mode");
    if (animation.isBlank()) throw new IllegalArgumentException("animation must not be blank");
    if (mode.isBlank()) throw new IllegalArgumentException("mode must not be blank");
    if (!Float.isFinite(speed) || speed <= 0.0f) {
      throw new IllegalArgumentException("speed must be finite and > 0");
    }
    if (startFrame < 0) throw new IllegalArgumentException("startFrame must be >= 0");
    if (endFrame != -1 && endFrame < startFrame) {
      throw new IllegalArgumentException("endFrame must be -1 or >= startFrame");
    }
  }

  /**
   * Creates a default one-shot playback request that overrides lower-priority animations.
   */
  public static @NotNull AnimationRequest playOnce(final @NotNull String animation) {
    return new AnimationRequest(animation, "play-once", 1.0f, true, null, 0, -1);
  }

  /**
   * Creates a default looping playback request for continuous idle or movement states.
   */
  public static @NotNull AnimationRequest loop(final @NotNull String animation) {
    return new AnimationRequest(animation, "loop", 1.0f, false, null, 0, -1);
  }
}
