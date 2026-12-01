package io.github.neoramm.deltapets.api.event;

import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.XpSourceType;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Cancellable event fired before experience points are credited to an active pet.
 */
public final class PetExpGainEvent extends DeltaPetEvent implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();

  private final ActivePet pet;
  private final XpSourceType source;
  private double amount;
  private boolean cancelled;

  /**
   * Creates an experience gain event for the pet, experience source, and pending amount.
   */
  public PetExpGainEvent(
    final @NotNull ActivePet pet,
    final @NotNull XpSourceType source,
    final double amount
  ) {
    this.pet = Objects.requireNonNull(pet, "pet");
    this.source = Objects.requireNonNull(source, "source");
    if (!Double.isFinite(amount) || amount < 0.0) {
      throw new IllegalArgumentException("amount must be finite and >= 0.0");
    }
    this.amount = amount;
  }

  /**
   * Returns the active pet receiving the experience points.
   */
  public @NotNull ActivePet pet() {
    return pet;
  }

  /**
   * Returns the gameplay source that generated the experience gain.
   */
  public @NotNull XpSourceType source() {
    return source;
  }

  /**
   * Returns the amount of experience points to be awarded.
   */
  public double amount() {
    return amount;
  }

  /**
   * Overrides the amount of experience points awarded before credit is applied.
   */
  public void amount(final double amount) {
    if (!Double.isFinite(amount) || amount < 0.0) {
      throw new IllegalArgumentException("amount must be finite and >= 0.0");
    }
    this.amount = amount;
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
