package io.github.neoramm.deltapets.api.event;

import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.UUID;

/**
 * Event fired when a pet finishes an assigned mission.
 */
public final class PetMissionCompleteEvent extends DeltaPetEvent {

  private static final HandlerList HANDLERS = new HandlerList();

  private final UUID ownerUuid;
  private final UUID petUuid;
  private final String missionId;

  /**
   * Creates a mission completion event for the owner, assigned pet, and mission identifier.
   */
  public PetMissionCompleteEvent(
    final @NotNull UUID ownerUuid,
    final @NotNull UUID petUuid,
    final @NotNull String missionId
  ) {
    this.ownerUuid = Objects.requireNonNull(ownerUuid, "ownerUuid");
    this.petUuid = Objects.requireNonNull(petUuid, "petUuid");
    this.missionId = Objects.requireNonNull(missionId, "missionId");
    if (missionId.isBlank()) throw new IllegalArgumentException("missionId must not be blank");
  }

  /**
   * Returns the unique identifier of the player who owns the pet.
   */
  public @NotNull UUID ownerUuid() {
    return ownerUuid;
  }

  /**
   * Returns the unique identifier of the pet that completed the mission.
   */
  public @NotNull UUID petUuid() {
    return petUuid;
  }

  /**
   * Returns the identifier of the completed mission definition.
   */
  public @NotNull String missionId() {
    return missionId;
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
