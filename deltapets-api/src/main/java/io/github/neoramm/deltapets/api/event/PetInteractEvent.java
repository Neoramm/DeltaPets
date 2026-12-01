package io.github.neoramm.deltapets.api.event;

import io.github.neoramm.deltapets.api.model.ActivePet;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Cancellable event fired when a player triggers a configured interaction with an active pet.
 */
public final class PetInteractEvent extends DeltaPetEvent implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();

  private final Player player;
  private final ActivePet pet;
  private final String interactionId;
  private boolean cancelled;

  /**
   * Creates an interaction event for the player, target active pet, and interaction identifier.
   */
  public PetInteractEvent(
    final @NotNull Player player,
    final @NotNull ActivePet pet,
    final @NotNull String interactionId
  ) {
    this.player = Objects.requireNonNull(player, "player");
    this.pet = Objects.requireNonNull(pet, "pet");
    this.interactionId = Objects.requireNonNull(interactionId, "interactionId");
    if (interactionId.isBlank()) throw new IllegalArgumentException("interactionId must not be blank");
  }

  /**
   * Returns the player triggering the pet interaction.
   */
  public @NotNull Player player() {
    return player;
  }

  /**
   * Returns the active pet targeted by the interaction.
   */
  public @NotNull ActivePet pet() {
    return pet;
  }

  /**
   * Returns the identifier of the configured interaction being executed.
   */
  public @NotNull String interactionId() {
    return interactionId;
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
