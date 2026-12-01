package io.github.neoramm.deltapets.api.event;

import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.PetSpecies;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Cancellable event fired before an active pet evolves into a new species.
 */
public final class PetEvolutionEvent extends DeltaPetEvent implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();

  private final ActivePet pet;
  private final PetSpecies previousSpecies;
  private final PetSpecies targetSpecies;
  private boolean cancelled;

  /**
   * Creates an evolution event for the active pet and its previous and target species.
   */
  public PetEvolutionEvent(
    final @NotNull ActivePet pet,
    final @NotNull PetSpecies previousSpecies,
    final @NotNull PetSpecies targetSpecies
  ) {
    this.pet = Objects.requireNonNull(pet, "pet");
    this.previousSpecies = Objects.requireNonNull(previousSpecies, "previousSpecies");
    this.targetSpecies = Objects.requireNonNull(targetSpecies, "targetSpecies");
  }

  /**
   * Returns the active pet undergoing evolution.
   */
  public @NotNull ActivePet pet() {
    return pet;
  }

  /**
   * Returns the species held by the pet before evolution.
   */
  public @NotNull PetSpecies previousSpecies() {
    return previousSpecies;
  }

  /**
   * Returns the species the pet is evolving into.
   */
  public @NotNull PetSpecies targetSpecies() {
    return targetSpecies;
  }

  @Override
  public boolean isCancelled() {
    return cancelled;
  }

  @Override
  public void setCancelled(final boolean cancel) {
    this.cancelled = cancel;
  }

  @Override
  public @NotNull HandlerList getHandlers() {
    return HANDLERS;
  }

  /**
   * Returns the shared Bukkit handler list for this event type.
   */
  public static @NotNull HandlerList getHandlerList() {
    return HANDLERS;
  }
}
