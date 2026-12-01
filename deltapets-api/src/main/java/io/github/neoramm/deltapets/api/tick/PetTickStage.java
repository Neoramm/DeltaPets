package io.github.neoramm.deltapets.api.tick;

import io.github.neoramm.deltapets.api.model.ActivePet;
import org.jetbrains.annotations.NotNull;

/**
 * Modular per-tick execution stage invoked by the centralized active pet tick pipeline.
 */
@FunctionalInterface
public interface PetTickStage {

  /**
   * Executes this stage's per-tick update for the active pet at the current server tick count.
   */
  void tick(final @NotNull ActivePet pet, final long tickCount);
}
