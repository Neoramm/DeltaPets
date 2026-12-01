package io.github.neoramm.deltapets.api.model;

/**
 * Mechanism used to recover a fainted pet back into an active state.
 */
public enum ReviveMode {
  /**
   * Automatically revives the fainted pet after a cooldown timer elapses.
   */
  AUTO_TIMER,
  /**
   * Revives the fainted pet immediately upon paying a currency fee.
   */
  CURRENCY,
  /**
   * Revives the fainted pet by consuming a designated recovery item.
   */
  ITEM_RESOURCE
}
