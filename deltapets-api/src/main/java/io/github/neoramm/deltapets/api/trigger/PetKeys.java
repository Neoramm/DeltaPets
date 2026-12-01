package io.github.neoramm.deltapets.api.trigger;

import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.PetSpecies;
import io.github.neoramm.triggerengine.core.api.ContextKey;
import io.github.neoramm.triggerengine.core.api.NumberKey;
import io.github.neoramm.triggerengine.core.api.ScratchKey;
import org.jetbrains.annotations.NotNull;

/**
 * Per-engine registered context, numeric, and scratch keys for pet trigger evaluation.
 */
public interface PetKeys {

  /**
   * Returns the context key referencing the active pet associated with a trigger event.
   */
  @NotNull ContextKey<ActivePet> pet();

  /**
   * Returns the context key referencing the species definition of the triggering pet.
   */
  @NotNull ContextKey<PetSpecies> petSpecies();

  /**
   * Returns the numeric key exposing the active pet's current level.
   */
  @NotNull NumberKey petLevel();

  /**
   * Returns the numeric key exposing the active pet's rarity weight order.
   */
  @NotNull NumberKey petRarity();

  /**
   * Returns the numeric key exposing the active pet's grade multiplier or ordinal.
   */
  @NotNull NumberKey petGrade();

  /**
   * Returns the numeric key exposing the active pet's current happiness value.
   */
  @NotNull NumberKey petHappiness();

  /**
   * Returns the numeric key exposing the active pet's current hunger value.
   */
  @NotNull NumberKey petHunger();

  /**
   * Returns the numeric key exposing the active slot index occupied by the pet.
   */
  @NotNull NumberKey petSlot();

  /**
   * Returns the scratch key holding a reusable {@link PetSlotScan} for multi-slot trigger evaluation.
   */
  @NotNull ScratchKey<PetSlotScan> slotScan();
}
