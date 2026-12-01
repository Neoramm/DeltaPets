package io.github.neoramm.deltapets.api.protection;

/**
 * Region permission flag governing pet actions within protected territories.
 */
public enum PetRegionFlag {
  /**
   * Allows summoning or keeping an active pet spawned inside the region.
   */
  PET_SUMMON,
  /**
   * Allows players to ride mounted pets inside the region.
   */
  PET_MOUNT,
  /**
   * Allows combat pets to attack or engage targets inside the region.
   */
  PET_COMBAT,
  /**
   * Allows pet active or passive abilities to trigger inside the region.
   */
  PET_ABILITY,
  /**
   * Allows pets to pick up nearby items inside the region.
   */
  PET_PICKUP,
  /**
   * Forces active pets to hide while inside the region.
   */
  PET_HIDE,
  /**
   * Allows capturing wild entities as pets inside the region.
   */
  PET_CAPTURE
}
