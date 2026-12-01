package io.github.neoramm.deltapets.storage.spi;

import io.github.neoramm.deltapets.api.storage.SerializedPetData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Sparse persistence record containing core player preferences, active module payloads, and owned pets.
 */
public record PlayerStorageRecord(
        @NotNull UUID playerUuid,
        @NotNull String language,
        boolean hideOthers,
        boolean reduceMotion,
        @NotNull @Unmodifiable Map<String, byte[]> modulePayloads,
        @NotNull @Unmodifiable List<SerializedPetData> pets
) {

    /**
     * Validates player identity, locale code, and snapshots module payload and pet collections.
     */
    public PlayerStorageRecord {
        Objects.requireNonNull(playerUuid, "playerUuid");
        Objects.requireNonNull(language, "language");
        Objects.requireNonNull(modulePayloads, "modulePayloads");
        Objects.requireNonNull(pets, "pets");
        if (language.isBlank()) throw new IllegalArgumentException("language must not be blank");
        modulePayloads = Map.copyOf(modulePayloads);
        for (final String key : modulePayloads.keySet()) {
            if (key.isBlank()) throw new IllegalArgumentException("modulePayloads keys must not be blank");
        }
        pets = List.copyOf(pets);
    }

    /**
     * Creates an empty baseline storage record with default preferences and no persisted module data.
     */
    public static @NotNull PlayerStorageRecord empty(
            final @NotNull UUID playerUuid,
            final @NotNull String language
    ) {
        return new PlayerStorageRecord(playerUuid, language, false, false, Map.of(), List.of());
    }
}
