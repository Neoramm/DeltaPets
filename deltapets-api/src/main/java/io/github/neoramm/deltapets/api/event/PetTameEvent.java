package io.github.neoramm.deltapets.api.event;

import io.github.neoramm.deltapets.api.model.PetSnapshot;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Event fired after a player successfully tames or acquires a new pet.
 */
public final class PetTameEvent extends DeltaPetEvent {

  private static final HandlerList HANDLERS = new HandlerList();

  private final Player player;
  private final PetSnapshot petSnapshot;

  /**
   * Creates a tame event for the owner and the newly acquired pet snapshot.
   */
  public PetTameEvent(final @NotNull Player player, final @NotNull PetSnapshot petSnapshot) {
    this.player = Objects.requireNonNull(player, "player");
    this.petSnapshot = Objects.requireNonNull(petSnapshot, "petSnapshot");
  }

  /**
   * Returns the player who tamed or acquired the pet.
   */
  public @NotNull Player player() {
    return player;
  }

  /**
   * Returns the snapshot of the newly tamed pet.
   */
  public @NotNull PetSnapshot petSnapshot() {
    return petSnapshot;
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
