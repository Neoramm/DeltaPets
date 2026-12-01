package io.github.neoramm.deltapets.api.event;

import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.UUID;

/**
 * Event fired when a rented pet's lease duration expires.
 */
public final class PetRentExpireEvent extends DeltaPetEvent {

  private static final HandlerList HANDLERS = new HandlerList();

  private final UUID ownerUuid;
  private final UUID petUuid;
  private final String speciesId;

  /**
   * Creates a rent expiration event for the owner, rented pet UUID, and species identifier.
   */
  public PetRentExpireEvent(
    final @NotNull UUID ownerUuid,
    final @NotNull UUID petUuid,
    final @NotNull String speciesId
  ) {
    this.ownerUuid = Objects.requireNonNull(ownerUuid, "ownerUuid");
    this.petUuid = Objects.requireNonNull(petUuid, "petUuid");
    this.speciesId = Objects.requireNonNull(speciesId, "speciesId");
    if (speciesId.isBlank()) throw new IllegalArgumentException("speciesId must not be blank");
  }

  /**
   * Returns the unique identifier of the player whose pet lease expired.
   */
  public @NotNull UUID ownerUuid() {
    return ownerUuid;
  }

  /**
   * Returns the unique identifier of the expired rented pet.
   */
  public @NotNull UUID petUuid() {
    return petUuid;
  }

  /**
   * Returns the species identifier of the expired rented pet.
   */
  public @NotNull String speciesId() {
    return speciesId;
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
