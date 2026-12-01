package io.github.neoramm.deltapets.api.model;

/**
 * Spatial locomotion style used by an active pet while following its owner.
 */
public enum PetMovementMode {
  /**
   * Follows the owner along walkable terrain surfaces.
   */
  GROUND,
  /**
   * Floats or glides smoothly above the ground near the owner.
   */
  HOVER,
  /**
   * Circles continuously around the owner at a fixed offset radius.
   */
  ORBIT,
  /**
   * Perches on the owner's shoulder or head position.
   */
  SHOULDER
}
