package io.github.neoramm.deltapets.api.sync;

import io.github.neoramm.deltapets.api.storage.SerializedPetData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Compact proxy transfer packet carrying sparse player and active pet state between servers.
 */
public record CrossServerTransferPayload(
  @NotNull UUID playerUuid,
  @NotNull String sourceServer,
  @NotNull String targetServer,
  long timestampMillis,
  @NotNull String language,
  boolean hideOthers,
  boolean reduceMotion,
  @NotNull @Unmodifiable Map<String, byte[]> playerModulePayloads,
  @NotNull @Unmodifiable List<SerializedPetData> activePets
) {

  /**
   * Validates server transfer metadata, timestamps, and creates immutable copies of payloads and pets.
   */
  public CrossServerTransferPayload {
    Objects.requireNonNull(playerUuid, "playerUuid");
    Objects.requireNonNull(sourceServer, "sourceServer");
    Objects.requireNonNull(targetServer, "targetServer");
    Objects.requireNonNull(language, "language");
    Objects.requireNonNull(playerModulePayloads, "playerModulePayloads");
    Objects.requireNonNull(activePets, "activePets");
    if (sourceServer.isBlank()) throw new IllegalArgumentException("sourceServer must not be blank");
    if (targetServer.isBlank()) throw new IllegalArgumentException("targetServer must not be blank");
    if (language.isBlank()) throw new IllegalArgumentException("language must not be blank");
    if (timestampMillis < 0L) throw new IllegalArgumentException("timestampMillis must not be negative");
    playerModulePayloads = Map.copyOf(playerModulePayloads);
    activePets = List.copyOf(activePets);
  }
}
