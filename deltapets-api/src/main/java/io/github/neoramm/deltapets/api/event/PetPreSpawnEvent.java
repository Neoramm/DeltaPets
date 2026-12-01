package io.github.neoramm.deltapets.api.event;

import io.github.neoramm.deltapets.api.model.PetSnapshot;
import io.github.neoramm.deltapets.api.model.PetSpecies;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Cancellable event fired before a pet is summoned into an active slot for its owner.
 */
public final class PetPreSpawnEvent extends DeltaPetEvent implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();

  private final Player owner;
  private final PetSpecies species;
  private final PetSnapshot snapshot;
  private final int slot;
  private boolean cancelled;

  /**
   * Creates a pre-spawn event for the owner, species definition, pet snapshot, and target slot.
   */
  public PetPreSpawnEvent(
    final @NotNull Player owner,
    final @NotNull PetSpecies species,
    final @NotNull PetSnapshot snapshot,
    final int slot
  ) {
    this.owner = Objects.requireNonNull(owner, "owner");
    this.species = Objects.requireNonNull(species, "species");
    this.snapshot = Objects.requireNonNull(snapshot, "snapshot");
    if (slot < 0) throw new IllegalArgumentException("slot must be >= 0");
    this.slot = slot;
  }

  /**
   * Returns the player summoning the pet.
   */
  public @NotNull Player owner() {
    return owner;
  }

  /**
   * Returns the catalog species definition of the pet being summoned.
   */
  public @NotNull PetSpecies species() {
    return species;
  }

  /**
   * Returns the persisted snapshot of the pet about to spawn.
   */
  public @NotNull PetSnapshot snapshot() {
    return snapshot;
  }

  /**
   * Returns the active slot index assigned to the summoned pet.
   */
  public int slot() {
    return slot;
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
