package io.github.neoramm.deltapets.api.event;

import org.bukkit.event.Event;

/**
 * Base Bukkit event extended by all DeltaPets lifecycle, progression, and gameplay events.
 */
public abstract class DeltaPetEvent extends Event {

  /**
   * Creates a synchronous pet event dispatched on the main or region thread.
   */
  protected DeltaPetEvent() {
    super(false);
  }

  /**
   * Creates a pet event explicitly marking whether dispatch occurs asynchronously.
   */
  protected DeltaPetEvent(final boolean async) {
    super(async);
  }
}
