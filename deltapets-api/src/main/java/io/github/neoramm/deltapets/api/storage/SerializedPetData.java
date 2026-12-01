package io.github.neoramm.deltapets.api.storage;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Portable pet representation carrying only core identity and active non-default module payloads.
 */
public record SerializedPetData(
  @NotNull UUID petUuid,
  @NotNull UUID ownerUuid,
  @NotNull String speciesId,
  @Nullable String customName,
  int activeSlot,
  @Nullable String activeSkin,
  boolean packagedAsEgg,
  @NotNull @Unmodifiable Map<String, byte[]> modulePayloads
) {

  /**
   * Validates core pet identifiers, slot bounds, and snapshots the module payload map.
   */
  public SerializedPetData {
    Objects.requireNonNull(petUuid, "petUuid");
    Objects.requireNonNull(ownerUuid, "ownerUuid");
    Objects.requireNonNull(speciesId, "speciesId");
    Objects.requireNonNull(modulePayloads, "modulePayloads");
    if (speciesId.isBlank()) throw new IllegalArgumentException("speciesId must not be blank");
    if (activeSlot < -1) throw new IllegalArgumentException("activeSlot must be >= -1");
    modulePayloads = Map.copyOf(modulePayloads);
  }
}
