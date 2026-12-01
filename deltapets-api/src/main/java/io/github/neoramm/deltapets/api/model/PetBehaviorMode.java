package io.github.neoramm.deltapets.api.model;

/**
 * Combat and utility AI stance governing how a living or RPG pet reacts to nearby entities.
 */
public enum PetBehaviorMode {
  /**
   * Passive stance that avoids engaging targets in combat.
   */
  FRIENDLY,
  /**
   * Defends the owner by attacking entities that threaten or hit them.
   */
  PROTECTIVE,
  /**
   * Actively seeks and attacks nearby hostile targets.
   */
  AGGRESSIVE,
  /**
   * Focuses on healing, buffing, or shielding the owner and allies.
   */
  SUPPORTIVE,
  /**
   * Prioritizes automated farming, gathering, or resource tasks.
   */
  FARM,
  /**
   * Coordinated offensive stance optimized for boss or raid encounters.
   */
  RAID,
  /**
   * Competitive stance restricted to organized pet duel matches.
   */
  DUEL
}
