package io.github.neoramm.deltapets.api.event;

import io.github.neoramm.deltapets.api.model.PetSnapshot;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Event fired when two parent pets finish breeding and produce an offspring pet.
 */
public final class PetBreedCompleteEvent extends DeltaPetEvent {

  private static final HandlerList HANDLERS = new HandlerList();

  private final Player player;
  private final PetSnapshot parentA;
  private final PetSnapshot parentB;
  private final PetSnapshot offspring;

  /**
   * Creates a breeding completion event with the owner, both parents, and the resulting offspring.
   */
  public PetBreedCompleteEvent(
    final @NotNull Player player,
    final @NotNull PetSnapshot parentA,
    final @NotNull PetSnapshot parentB,
    final @NotNull PetSnapshot offspring
  ) {
    this.player = Objects.requireNonNull(player, "player");
    this.parentA = Objects.requireNonNull(parentA, "parentA");
    this.parentB = Objects.requireNonNull(parentB, "parentB");
    this.offspring = Objects.requireNonNull(offspring, "offspring");
  }

  /**
   * Returns the player who initiated and owns the bred offspring.
   */
  public @NotNull Player player() {
    return player;
  }

  /**
   * Returns the snapshot of the first parent pet.
   */
  public @NotNull PetSnapshot parentA() {
    return parentA;
  }

  /**
   * Returns the snapshot of the second parent pet.
   */
  public @NotNull PetSnapshot parentB() {
    return parentB;
  }

  /**
   * Returns the snapshot of the newly produced offspring pet.
   */
  public @NotNull PetSnapshot offspring() {
    return offspring;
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
