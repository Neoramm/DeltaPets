package io.github.neoramm.deltapets.api.event;

import io.github.neoramm.deltapets.api.model.ActivePet;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Event fired when an active pet advances to a higher level.
 */
public final class PetLevelUpEvent extends DeltaPetEvent {

  private static final HandlerList HANDLERS = new HandlerList();

  private final ActivePet pet;
  private final int previousLevel;
  private final int newLevel;

  /**
   * Creates a level-up event recording the active pet and its previous and new levels.
   */
  public PetLevelUpEvent(
    final @NotNull ActivePet pet,
    final int previousLevel,
    final int newLevel
  ) {
    this.pet = Objects.requireNonNull(pet, "pet");
    if (previousLevel < 0) throw new IllegalArgumentException("previousLevel must be >= 0");
    if (newLevel < previousLevel) throw new IllegalArgumentException("newLevel must be >= previousLevel");
    this.previousLevel = previousLevel;
    this.newLevel = newLevel;
  }

  /**
   * Returns the active pet that leveled up.
   */
  public @NotNull ActivePet pet() {
    return pet;
  }

  /**
   * Returns the pet's level immediately prior to leveling up.
   */
  public int previousLevel() {
    return previousLevel;
  }

  /**
   * Returns the new progression level reached by the pet.
   */
  public int newLevel() {
    return newLevel;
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
