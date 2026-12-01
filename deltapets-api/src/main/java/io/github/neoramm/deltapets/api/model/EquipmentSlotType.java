package io.github.neoramm.deltapets.api.model;

/**
 * Equipment slot category available for equipping items onto a pet.
 */
public enum EquipmentSlotType {
  /**
   * Neck accessory slot for defensive or utility collars.
   */
  COLLAR,
  /**
   * Body gear slot for mounts, saddles, or armor harnesses.
   */
  HARNESS,
  /**
   * Offensive claw slot boosting melee or critical combat stats.
   */
  CLAWS,
  /**
   * General held-item slot for Skyblock-style pet items and charms.
   */
  HELD_ITEM
}
