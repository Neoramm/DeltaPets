package io.github.neoramm.deltapets.api.trigger;

import io.github.neoramm.triggerengine.core.api.TriggerType;
import org.jetbrains.annotations.NotNull;

/**
 * Per-engine registered trigger types emitted across pet lifecycle and gameplay events.
 */
public interface PetTriggerTypes {

  /**
   * Returns the trigger type emitted when an active pet is summoned.
   */
  @NotNull TriggerType petSummon();

  /**
   * Returns the trigger type emitted when an active pet is despawned.
   */
  @NotNull TriggerType petDespawn();

  /**
   * Returns the trigger type emitted when a player interacts with an active pet.
   */
  @NotNull TriggerType petInteract();

  /**
   * Returns the trigger type emitted when a player pets an active pet.
   */
  @NotNull TriggerType petPetting();

  /**
   * Returns the trigger type emitted when a pet gains a level.
   */
  @NotNull TriggerType petLevelUp();

  /**
   * Returns the trigger type emitted when a pet evolves into a new species.
   */
  @NotNull TriggerType petEvolve();

  /**
   * Returns the trigger type emitted when a pet advances a prestige tier.
   */
  @NotNull TriggerType petPrestige();

  /**
   * Returns the trigger type emitted when a pet is fed a consumable item.
   */
  @NotNull TriggerType petFeed();

  /**
   * Returns the trigger type emitted for periodic or custom pet signal ticks.
   */
  @NotNull TriggerType petSignal();

  /**
   * Returns the trigger type emitted when a player mounts an active pet.
   */
  @NotNull TriggerType petMount();

  /**
   * Returns the trigger type emitted when a player dismounts from an active pet.
   */
  @NotNull TriggerType petDismount();

  /**
   * Returns the trigger type emitted when a pet enters a duel match.
   */
  @NotNull TriggerType petDuelStart();

  /**
   * Returns the trigger type emitted when a pet wins a duel match.
   */
  @NotNull TriggerType petDuelWin();

  /**
   * Returns the trigger type emitted when a combat pet drops to low health.
   */
  @NotNull TriggerType petLowHealth();
}
