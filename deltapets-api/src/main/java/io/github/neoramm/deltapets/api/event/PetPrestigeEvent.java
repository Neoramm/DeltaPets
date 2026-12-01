package io.github.neoramm.deltapets.api.event;

import io.github.neoramm.deltapets.api.model.ActivePet;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Cancellable event fired before an active pet ascends to a higher prestige tier.
 */
public final class PetPrestigeEvent extends DeltaPetEvent implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();

  private final ActivePet pet;
  private final int previousPrestige;
  private final int newPrestige;
  private boolean cancelled;

  /**
   * Creates a prestige event for the active pet and its previous and target prestige tiers.
   */
  public PetPrestigeEvent(
    final @NotNull ActivePet pet,
    final int previousPrestige,
    final int newPrestige
  ) {
    this.pet = Objects.requireNonNull(pet, "pet");
    if (previousPrestige < 0) throw new IllegalArgumentException("previousPrestige must be >= 0");
    if (newPrestige < previousPrestige) {
      throw new IllegalArgumentException("newPrestige must be >= previousPrestige");
    }
    this.previousPrestige = previousPrestige;
    this.newPrestige = newPrestige;
  }

  /**
   * Returns the active pet advancing in prestige.
   */
  public @NotNull ActivePet pet() {
    return pet;
  }

  /**
   * Returns the prestige tier held by the pet before ascending.
   */
  public int previousPrestige() {
    return previousPrestige;
  }

  /**
   * Returns the new prestige tier the pet will attain.
   */
  public int newPrestige() {
    return newPrestige;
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
