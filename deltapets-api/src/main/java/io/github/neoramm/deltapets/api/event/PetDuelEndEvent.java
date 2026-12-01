package io.github.neoramm.deltapets.api.event;

import io.github.neoramm.deltapets.api.model.ActivePet;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.UUID;

/**
 * Event fired when a pet duel concludes with a winner, loser, and ELO adjustment.
 */
public final class PetDuelEndEvent extends DeltaPetEvent {

  private static final HandlerList HANDLERS = new HandlerList();

  private final UUID winnerUuid;
  private final UUID loserUuid;
  private final ActivePet winnerPet;
  private final ActivePet loserPet;
  private final int eloDelta;
  private final long durationMillis;

  /**
   * Creates a duel completion event recording the participants, ELO delta, and match duration.
   */
  public PetDuelEndEvent(
    final @NotNull UUID winnerUuid,
    final @NotNull UUID loserUuid,
    final @NotNull ActivePet winnerPet,
    final @NotNull ActivePet loserPet,
    final int eloDelta,
    final long durationMillis
  ) {
    this.winnerUuid = Objects.requireNonNull(winnerUuid, "winnerUuid");
    this.loserUuid = Objects.requireNonNull(loserUuid, "loserUuid");
    this.winnerPet = Objects.requireNonNull(winnerPet, "winnerPet");
    this.loserPet = Objects.requireNonNull(loserPet, "loserPet");
    if (durationMillis < 0L) throw new IllegalArgumentException("durationMillis must be >= 0");
    this.eloDelta = eloDelta;
    this.durationMillis = durationMillis;
  }

  /**
   * Returns the unique identifier of the winning player.
   */
  public @NotNull UUID winnerUuid() {
    return winnerUuid;
  }

  /**
   * Returns the unique identifier of the losing player.
   */
  public @NotNull UUID loserUuid() {
    return loserUuid;
  }

  /**
   * Returns the active pet belonging to the winning player.
   */
  public @NotNull ActivePet winnerPet() {
    return winnerPet;
  }

  /**
   * Returns the active pet belonging to the losing player.
   */
  public @NotNull ActivePet loserPet() {
    return loserPet;
  }

  /**
   * Returns the rating delta transferred as a result of the duel outcome.
   */
  public int eloDelta() {
    return eloDelta;
  }

  /**
   * Returns the elapsed duration of the duel in milliseconds.
   */
  public long durationMillis() {
    return durationMillis;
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
