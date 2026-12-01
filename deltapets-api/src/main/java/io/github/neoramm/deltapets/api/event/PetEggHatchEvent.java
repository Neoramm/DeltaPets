package io.github.neoramm.deltapets.api.event;

import io.github.neoramm.deltapets.api.model.PetSnapshot;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Event fired when a player hatches a pet egg into a new pet instance.
 */
public final class PetEggHatchEvent extends DeltaPetEvent {

  private static final HandlerList HANDLERS = new HandlerList();

  private final Player player;
  private final String eggId;
  private final PetSnapshot hatchedPet;

  /**
   * Creates an egg hatch event for the player, egg identifier, and hatched pet snapshot.
   */
  public PetEggHatchEvent(
    final @NotNull Player player,
    final @NotNull String eggId,
    final @NotNull PetSnapshot hatchedPet
  ) {
    this.player = Objects.requireNonNull(player, "player");
    this.eggId = Objects.requireNonNull(eggId, "eggId");
    if (eggId.isBlank()) throw new IllegalArgumentException("eggId must not be blank");
    this.hatchedPet = Objects.requireNonNull(hatchedPet, "hatchedPet");
  }

  /**
   * Returns the player who hatched the egg.
   */
  public @NotNull Player player() {
    return player;
  }

  /**
   * Returns the identifier of the egg definition that hatched.
   */
  public @NotNull String eggId() {
    return eggId;
  }

  /**
   * Returns the snapshot of the newly hatched pet.
   */
  public @NotNull PetSnapshot hatchedPet() {
    return hatchedPet;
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
