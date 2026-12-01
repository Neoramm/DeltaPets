package io.github.neoramm.deltapets.api.model;

/**
 * Core RPG attribute used for pet stat scaling and combat calculations.
 */
public enum AspectAttribute {
  /**
   * Increases physical attack damage dealt by combat pets.
   */
  STRENGTH,
  /**
   * Increases maximum health and survivability.
   */
  VITALITY,
  /**
   * Reduces incoming physical and magical damage.
   */
  DEFENSE,
  /**
   * Increases movement speed, attack cadence, or dodge potential.
   */
  AGILITY,
  /**
   * Increases ability power, mana scaling, or magic damage.
   */
  INTELLIGENCE
}
