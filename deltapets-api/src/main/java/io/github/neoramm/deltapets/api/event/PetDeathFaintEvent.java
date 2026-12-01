package io.github.neoramm.deltapets.api.event;

import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.ReviveMode;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Event fired when an active combat pet faints upon losing all health.
 */
public final class PetDeathFaintEvent extends DeltaPetEvent {

  private static final HandlerList HANDLERS = new HandlerList();

  private final ActivePet pet;
  private final ReviveMode reviveMode;

  /**
   * Creates a faint event for the defeated active pet and its configured recovery mode.
   */
  public PetDeathFaintEvent(final @NotNull ActivePet pet, final @NotNull ReviveMode reviveMode) {
    this.pet = Objects.requireNonNull(pet, "pet");
    this.reviveMode = Objects.requireNonNull(reviveMode, "reviveMode");
  }

  /**
   * Returns the active pet that fainted in combat.
   */
  public @NotNull ActivePet pet() {
    return pet;
  }

  /**
   * Returns the recovery mechanism required to revive this fainted pet.
   */
  public @NotNull ReviveMode reviveMode() {
    return reviveMode;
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
