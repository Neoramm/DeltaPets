package io.github.neoramm.deltapets.api.event;

import io.github.neoramm.deltapets.api.model.ActivePet;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Cancellable event fired when a player pets or performs an affection choreography with an active pet.
 */
public final class PetPettingEvent extends DeltaPetEvent implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();

  private final Player player;
  private final ActivePet pet;
  private final String choreographyId;
  private boolean cancelled;

  /**
   * Creates a petting event for the player, active pet, and choreography identifier.
   */
  public PetPettingEvent(
    final @NotNull Player player,
    final @NotNull ActivePet pet,
    final @NotNull String choreographyId
  ) {
    this.player = Objects.requireNonNull(player, "player");
    this.pet = Objects.requireNonNull(pet, "pet");
    this.choreographyId = Objects.requireNonNull(choreographyId, "choreographyId");
    if (choreographyId.isBlank()) throw new IllegalArgumentException("choreographyId must not be blank");
  }

  /**
   * Returns the player petting the active pet.
   */
  public @NotNull Player player() {
    return player;
  }

  /**
   * Returns the active pet receiving affection.
   */
  public @NotNull ActivePet pet() {
    return pet;
  }

  /**
   * Returns the identifier of the synchronized choreography played for the petting action.
   */
  public @NotNull String choreographyId() {
    return choreographyId;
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
