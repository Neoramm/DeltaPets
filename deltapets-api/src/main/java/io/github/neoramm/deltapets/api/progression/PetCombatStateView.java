package io.github.neoramm.deltapets.api.progression;

import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.PetBehaviorMode;
import org.jetbrains.annotations.NotNull;

/**
 * Read-only combat status view exposing an active pet's health, behavior stance, and faint state.
 */
public interface PetCombatStateView {

  /**
   * Returns the pet's current combat health points.
   */
  double health(final @NotNull ActivePet pet);

  /**
   * Returns the pet's maximum combat health capacity.
   */
  double maxHealth(final @NotNull ActivePet pet);

  /**
   * Returns the pet's active combat and utility AI stance.
   */
  @NotNull PetBehaviorMode behaviorMode(final @NotNull ActivePet pet);

  /**
   * Checks whether the pet is currently fainted and awaiting revival.
   */
  boolean isFainted(final @NotNull ActivePet pet);
}
