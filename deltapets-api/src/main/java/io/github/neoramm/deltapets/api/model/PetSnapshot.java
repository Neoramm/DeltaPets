package io.github.neoramm.deltapets.api.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable point-in-time snapshot of an owned pet's core identity and module payloads.
 */
public record PetSnapshot(
  @NotNull UUID uuid,
  @NotNull UUID ownerUuid,
  @NotNull String speciesId,
  @Nullable String customName,
  int activeSlot,
  @Nullable String activeSkin,
  boolean packagedAsEgg,
  @NotNull @Unmodifiable Map<String, byte[]> modulePayloads
) {

  /**
   * Validates core pet identity fields, active slot bounds, and creates an immutable payload copy.
   */
  public PetSnapshot {
    Objects.requireNonNull(uuid, "uuid");
    Objects.requireNonNull(ownerUuid, "ownerUuid");
    Objects.requireNonNull(speciesId, "speciesId");
    Objects.requireNonNull(modulePayloads, "modulePayloads");
    if (speciesId.isBlank()) throw new IllegalArgumentException("speciesId must not be blank");
    if (activeSlot < -1) throw new IllegalArgumentException("activeSlot must be >= -1");
    modulePayloads = Map.copyOf(modulePayloads);
  }
}
