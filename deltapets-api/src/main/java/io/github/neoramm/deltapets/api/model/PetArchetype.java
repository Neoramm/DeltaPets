package io.github.neoramm.deltapets.api.model;

/**
 * Behavioral and visual classification defining how a pet behaves and interacts with the world.
 */
public enum PetArchetype {
  /**
   * Purely visual companion with animations, trails, and cosmetics.
   */
  COSMETIC,
  /**
   * Combat-capable companion with health, AI behavior modes, and RPG scaling.
   */
  LIVING_RPG,
  /**
   * Non-combat companion providing passive stat boosts, triggers, or utility perks.
   */
  UTILITY_PASSIVE
}
