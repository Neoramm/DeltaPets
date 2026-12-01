package io.github.neoramm.deltapets.api.event;

import io.github.neoramm.deltapets.api.model.PetSnapshot;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Cancellable event fired before an owned pet is packaged into a tradeable egg item.
 */
public final class PetPackageToEggEvent extends DeltaPetEvent implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();

  private final Player player;
  private final PetSnapshot snapshot;
  private final double feeAmount;
  private boolean cancelled;

  /**
   * Creates a packaging event for the player, pet snapshot, and optional packaging fee.
   */
  public PetPackageToEggEvent(
    final @NotNull Player player,
    final @NotNull PetSnapshot snapshot,
    final double feeAmount
  ) {
    this.player = Objects.requireNonNull(player, "player");
    this.snapshot = Objects.requireNonNull(snapshot, "snapshot");
    if (!Double.isFinite(feeAmount) || feeAmount < 0.0) {
      throw new IllegalArgumentException("feeAmount must be finite and >= 0.0");
    }
    this.feeAmount = feeAmount;
  }

  /**
   * Returns the player packaging the owned pet into an egg item.
   */
  public @NotNull Player player() {
    return player;
  }

  /**
   * Returns the snapshot of the pet being converted into an egg.
   */
  public @NotNull PetSnapshot snapshot() {
    return snapshot;
  }

  /**
   * Returns the currency fee charged to package the pet.
   */
  public double feeAmount() {
    return feeAmount;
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
