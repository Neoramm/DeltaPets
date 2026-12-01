package io.github.neoramm.deltapets.api.event;

import io.github.neoramm.deltapets.api.model.ActivePet;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Cancellable event fired before a player feeds a configured food item to an active pet.
 */
public final class PetFeedEvent extends DeltaPetEvent implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();

  private final Player player;
  private final ActivePet pet;
  private final String foodId;
  private boolean cancelled;

  /**
   * Creates a feeding event for the player, target active pet, and food identifier.
   */
  public PetFeedEvent(
    final @NotNull Player player,
    final @NotNull ActivePet pet,
    final @NotNull String foodId
  ) {
    this.player = Objects.requireNonNull(player, "player");
    this.pet = Objects.requireNonNull(pet, "pet");
    this.foodId = Objects.requireNonNull(foodId, "foodId");
    if (foodId.isBlank()) throw new IllegalArgumentException("foodId must not be blank");
  }

  /**
   * Returns the player feeding the pet.
   */
  public @NotNull Player player() {
    return player;
  }

  /**
   * Returns the active pet being fed.
   */
  public @NotNull ActivePet pet() {
    return pet;
  }

  /**
   * Returns the identifier of the configured food item being consumed.
   */
  public @NotNull String foodId() {
    return foodId;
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
