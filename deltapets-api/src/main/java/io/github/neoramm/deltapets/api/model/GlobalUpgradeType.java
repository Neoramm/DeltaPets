package io.github.neoramm.deltapets.api.model;

/**
 * Account-wide progression upgrade affecting all pets owned by a player.
 */
public enum GlobalUpgradeType {
  /**
   * Increases the base rate at which pets discover experience orbs or bonus XP.
   */
  XP_FINDER,
  /**
   * Multiplies experience gained across all summoned pets.
   */
  XP_BOOSTER,
  /**
   * Improves the drop rate of pet candy consumables.
   */
  CANDY_FINDER,
  /**
   * Unlocks additional concurrent active pet slots for the player.
   */
  SLOT_UNLOCKER,
  /**
   * Raises the maximum achievable level cap across owned pets.
   */
  GLOBAL_LEVEL_CAP
}
