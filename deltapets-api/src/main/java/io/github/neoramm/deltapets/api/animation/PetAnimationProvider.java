package io.github.neoramm.deltapets.api.animation;

import io.github.neoramm.deltapets.api.model.ActivePet;
import org.jetbrains.annotations.NotNull;

/**
 * Bridge responsible for playing and stopping model animations on active pets.
 */
public interface PetAnimationProvider {

  /**
   * Plays the requested animation on the given active pet, returning {@code true} if triggered.
   */
  boolean play(final @NotNull ActivePet pet, final @NotNull AnimationRequest request);

  /**
   * Stops the named animation currently playing on the given active pet.
   */
  void stop(final @NotNull ActivePet pet, final @NotNull String animation);
}
