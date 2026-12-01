package io.github.neoramm.deltapets.api.model;

/**
 * Rendering technology used to display a pet to clients.
 */
public enum PetRenderBackend {
  /**
   * Packet-driven display entities with zero server-side entity overhead.
   */
  PACKET_DISPLAY,
  /**
   * Packet-driven virtual armor stands for legacy or head-pose rendering.
   */
  PACKET_ARMORSTAND,
  /**
   * Packet-driven virtual vanilla mob entities.
   */
  PACKET_VANILLA,
  /**
   * Animated multi-bone models rendered via ModelEngine.
   */
  MODEL_ENGINE,
  /**
   * Animated models rendered via BetterModel.
   */
  BETTER_MODEL,
  /**
   * Custom resource-pack assets resolved via Oraxen, ItemsAdder, or Nexo.
   */
  CUSTOM_ASSETS,
  /**
   * Real server-side living entity supporting physics and AI combat.
   */
  PHYSICAL_LIVING,
  /**
   * Logical companion without a spawned world entity representation.
   */
  INVENTORY_ONLY
}
