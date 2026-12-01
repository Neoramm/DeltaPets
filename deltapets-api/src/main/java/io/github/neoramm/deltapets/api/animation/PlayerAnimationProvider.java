package io.github.neoramm.deltapets.api.animation;

import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Bridge responsible for triggering and cancelling client-visible animations on players.
 */
public interface PlayerAnimationProvider {

  /**
   * Plays the requested animation on the specified player, returning {@code true} if triggered.
   */
  boolean play(final @NotNull UUID playerUuid, final @NotNull AnimationRequest request);

  /**
   * Stops the named animation currently playing on the specified player.
   */
  void stop(final @NotNull UUID playerUuid, final @NotNull String animation);
}
