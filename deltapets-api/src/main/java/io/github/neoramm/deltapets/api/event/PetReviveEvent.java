package io.github.neoramm.deltapets.api.event;

import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.ReviveMode;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Cancellable event fired before a fainted pet is revived for its owner.
 */
public final class PetReviveEvent extends DeltaPetEvent implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();

  private final Player player;
  private final ActivePet pet;
  private final ReviveMode reviveMode;
  private final double cost;
  private boolean cancelled;

  /**
   * Creates a revive event for the owner, fainted pet, recovery mode, and revival cost.
   */
  public PetReviveEvent(
    final @NotNull Player player,
    final @NotNull ActivePet pet,
    final @NotNull ReviveMode reviveMode,
    final double cost
  ) {
    this.player = Objects.requireNonNull(player, "player");
    this.pet = Objects.requireNonNull(pet, "pet");
    this.reviveMode = Objects.requireNonNull(reviveMode, "reviveMode");
    if (!Double.isFinite(cost) || cost < 0.0) {
      throw new IllegalArgumentException("cost must be finite and >= 0.0");
    }
    this.cost = cost;
  }

  /**
   * Returns the player whose fainted pet is being revived.
   */
  public @NotNull Player player() {
    return player;
  }

  /**
   * Returns the fainted active pet being restored.
   */
  public @NotNull ActivePet pet() {
    return pet;
  }

  /**
   * Returns the revival mechanism used to restore the pet.
   */
  public @NotNull ReviveMode reviveMode() {
    return reviveMode;
  }

  /**
   * Returns the currency or resource cost associated with this revival.
   */
  public double cost() {
    return cost;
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
