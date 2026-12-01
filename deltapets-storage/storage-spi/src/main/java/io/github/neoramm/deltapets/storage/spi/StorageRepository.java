package io.github.neoramm.deltapets.storage.spi;

import io.github.neoramm.deltapets.api.storage.SchemaMigration;
import io.github.neoramm.deltapets.api.storage.SerializedPetData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous persistence contract for reading and writing sparse player and pet records.
 */
public interface StorageRepository {

    /**
     * Returns the identifier of the storage backend backing this repository.
     */
    @NotNull String backendId();

    /**
     * Initializes backend connections and applies schema migrations belonging to enabled modules.
     */
    @NotNull CompletableFuture<Void> initialize(final @NotNull List<SchemaMigration> migrations);

    /**
     * Loads a player's core record and pets, including payloads solely for {@code activeModules}, or {@code null}.
     */
    @NotNull CompletableFuture<@Nullable PlayerStorageRecord> loadPlayer(
            final @NotNull UUID playerUuid,
            final @NotNull Set<String> activeModules
    );

    /**
     * Persists a player's core preferences, active module payloads, and pet states asynchronously.
     */
    @NotNull CompletableFuture<Void> savePlayer(final @NotNull PlayerStorageRecord record);

    /**
     * Persists or updates a single pet's core attributes and sparse module payloads asynchronously.
     */
    @NotNull CompletableFuture<Void> savePet(final @NotNull SerializedPetData pet);

    /**
     * Deletes a persisted pet and its associated module payloads asynchronously.
     */
    @NotNull CompletableFuture<Void> deletePet(final @NotNull UUID petUuid);

    /**
     * Removes all persisted tables, documents, or payloads owned by the specified module.
     */
    @NotNull CompletableFuture<Void> purgeModuleData(final @NotNull String moduleId);

    /**
     * Flushes pending asynchronous writes and releases underlying storage resources cleanly.
     */
    @NotNull CompletableFuture<Void> shutdown();
}
