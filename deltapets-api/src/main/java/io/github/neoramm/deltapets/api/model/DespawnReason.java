package io.github.neoramm.deltapets.api.model;

/**
 * Cause explaining why an active pet was despawned from the world.
 */
public enum DespawnReason {
  /**
   * Owner disconnected from the server.
   */
  PLAYER_QUIT,
  /**
   * Owner manually dismissed or unequipped the pet.
   */
  MANUAL,
  /**
   * Owner lost the permission required to keep the pet summoned.
   */
  PERMISSION_REVOKED,
  /**
   * Owner transitioned to a world where the pet is not allowed or respawned.
   */
  WORLD_SWITCH,
  /**
   * Protected region rules forced active pets to despawn.
   */
  REGION_HIDE,
  /**
   * Combat or PvP auto-hide rules dismissed the active pet.
   */
  AUTO_HIDE_PVP,
  /**
   * Living combat pet lost all health and fainted.
   */
  PET_FAINTED,
  /**
   * Pet was dispatched on an off-field mission.
   */
  SENT_TO_MISSION,
  /**
   * Pet was submitted to a Kat-style upgrade service.
   */
  SENT_TO_KAT,
  /**
   * Pet was converted into a tradeable egg item.
   */
  PACKAGED_TO_EGG,
  /**
   * Active slot was claimed by a newly summoned pet.
   */
  REPLACED_BY_SUMMON,
  /**
   * Auto-pet rules swapped this pet for another pet or preset.
   */
  AUTOPET_SWAP,
  /**
   * Pet duel concluded and cleanup dismissed the participant.
   */
  DUEL_END,
  /**
   * Plugin or feature module is shutting down.
   */
  PLUGIN_DISABLE
}
