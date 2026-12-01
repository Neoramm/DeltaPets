package io.github.neoramm.deltapets.api.event;

import io.github.neoramm.deltapets.api.model.ActivePet;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Event fired after an active pet has been spawned for its owner.
 */
public final class PetSpawnEvent extends DeltaPetEvent {

  private static final HandlerList HANDLERS = new HandlerList();

  private final ActivePet pet;

  /**
   * Creates a post-spawn event for the newly summoned active pet.
   */
  public PetSpawnEvent(final @NotNull ActivePet pet) {
    this.pet = Objects.requireNonNull(pet, "pet");
  }

  /**
   * Returns the active pet that was spawned into the world.
   */
  public @NotNull ActivePet pet() {
    return pet;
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
