package io.github.neoramm.deltapets.api.model;

/**
 * Effect category applied to a pet when consuming a food or consumable item.
 */
public enum PetFoodEffectType {
  /**
   * Restores health points to a living pet.
   */
  HEALTH,
  /**
   * Replenishes a pet's hunger meter.
   */
  HUNGER,
  /**
   * Replenishes a pet's thirst meter.
   */
  THIRST,
  /**
   * Boosts a pet's exercise or stamina satisfaction.
   */
  EXERCISE,
  /**
   * Increases a pet's happiness or affection level.
   */
  HAPPINESS,
  /**
   * Contributes progress toward taming a wild candidate.
   */
  TAME,
  /**
   * Grants direct pet experience points.
   */
  EXP,
  /**
   * Triggers or satisfies an item-based pet evolution requirement.
   */
  EVOLUTION,
  /**
   * Unlocks a species, skin, or ability slot upon consumption.
   */
  UNLOCK
}
