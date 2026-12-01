package io.github.neoramm.deltapets.api.boost;

import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Contributor providing additive bonus multipliers for a player and boost category.
 */
public interface BoostProvider {

  /**
   * Returns the unique identifier of this boost provider.
   */
  @NotNull String id();

  /**
   * Computes the additive bonus multiplier contributed for the player and boost category.
   */
  double additiveBonus(final @NotNull UUID playerUuid, final @NotNull BoostType type);
}
