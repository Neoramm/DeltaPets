package io.github.neoramm.deltapets.storage.spi;

import io.github.neoramm.deltapets.api.sync.SessionLockStatus;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Optimistic cross-server locking contract preventing pet duplication during proxy transfers.
 */
public interface SessionLockService {

    /**
     * Default safe maximum wait window in milliseconds during cross-server session handoffs.
     */
    long DEFAULT_TRANSFER_TIMEOUT_MILLIS = 1_500L;

    /**
     * Queries the current cross-server session lock status for the given player asynchronously.
     */
    @NotNull CompletableFuture<SessionLockStatus> lockStatus(final @NotNull UUID playerUuid);

    /**
     * Attempts to claim an optimistic session lock for {@code serverId} expiring after {@code ttlMillis}.
     */
    @NotNull CompletableFuture<Boolean> acquireLock(
            final @NotNull UUID playerUuid,
            final @NotNull String serverId,
            final long ttlMillis
    );

    /**
     * Releases an active session lock previously acquired by {@code serverId}.
     */
    @NotNull CompletableFuture<Void> releaseLock(
            final @NotNull UUID playerUuid,
            final @NotNull String serverId
    );

    /**
     * Waits asynchronously up to {@code timeoutMillis} for the player's session lock to become claimable.
     */
    @NotNull CompletableFuture<Boolean> awaitUnlock(final @NotNull UUID playerUuid, final long timeoutMillis);
}
