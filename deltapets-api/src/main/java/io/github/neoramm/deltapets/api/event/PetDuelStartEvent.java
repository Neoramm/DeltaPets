package io.github.neoramm.deltapets.api.event;

import io.github.neoramm.deltapets.api.model.ActivePet;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Cancellable event fired before a pet duel match begins between two players.
 */
public final class PetDuelStartEvent extends DeltaPetEvent implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();

  private final Player challenger;
  private final Player opponent;
  private final ActivePet challengerPet;
  private final ActivePet opponentPet;
  private final double stakeAmount;
  private boolean cancelled;

  /**
   * Creates a duel start event for the two competing players, their pets, and the wagered stake.
   */
  public PetDuelStartEvent(
    final @NotNull Player challenger,
    final @NotNull Player opponent,
    final @NotNull ActivePet challengerPet,
    final @NotNull ActivePet opponentPet,
    final double stakeAmount
  ) {
    this.challenger = Objects.requireNonNull(challenger, "challenger");
    this.opponent = Objects.requireNonNull(opponent, "opponent");
    this.challengerPet = Objects.requireNonNull(challengerPet, "challengerPet");
    this.opponentPet = Objects.requireNonNull(opponentPet, "opponentPet");
    if (!Double.isFinite(stakeAmount) || stakeAmount < 0.0) {
      throw new IllegalArgumentException("stakeAmount must be finite and >= 0.0");
    }
    this.stakeAmount = stakeAmount;
  }

  /**
   * Returns the player who initiated the duel challenge.
   */
  public @NotNull Player challenger() {
    return challenger;
  }

  /**
   * Returns the player accepting the duel challenge.
   */
  public @NotNull Player opponent() {
    return opponent;
  }

  /**
   * Returns the active pet fielded by the challenger.
   */
  public @NotNull ActivePet challengerPet() {
    return challengerPet;
  }

  /**
   * Returns the active pet fielded by the opponent.
   */
  public @NotNull ActivePet opponentPet() {
    return opponentPet;
  }

  /**
   * Returns the currency stake wagered on the duel match.
   */
  public double stakeAmount() {
    return stakeAmount;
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
