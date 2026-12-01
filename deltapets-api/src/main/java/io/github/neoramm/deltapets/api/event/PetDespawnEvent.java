package io.github.neoramm.deltapets.api.event;

import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.DespawnReason;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Event fired when an active pet is despawned from the world.
 */
public final class PetDespawnEvent extends DeltaPetEvent {

  private static final HandlerList HANDLERS = new HandlerList();

  private final ActivePet pet;
  private final DespawnReason reason;

  /**
   * Creates a despawn event for the dismissed active pet and despawn cause.
   */
  public PetDespawnEvent(final @NotNull ActivePet pet, final @NotNull DespawnReason reason) {
    this.pet = Objects.requireNonNull(pet, "pet");
    this.reason = Objects.requireNonNull(reason, "reason");
  }

  /**
   * Returns the active pet that was despawned.
   */
  public @NotNull ActivePet pet() {
    return pet;
  }

  /**
   * Returns the cause explaining why the pet was despawned.
   */
  public @NotNull DespawnReason reason() {
    return reason;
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
