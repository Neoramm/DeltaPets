package io.github.neoramm.deltapets.storage.spi;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Unchecked exception propagating storage backend, serialization, or lock failures with root causes intact.
 */
public final class StorageException extends RuntimeException {

    /**
     * Creates a storage exception describing a persistence failure.
     */
    public StorageException(final @NotNull String message) {
        super(Objects.requireNonNull(message, "message"));
    }

    /**
     * Creates a storage exception preserving both a contextual message and the underlying failure cause.
     */
    public StorageException(final @NotNull String message, final @NotNull Throwable cause) {
        super(Objects.requireNonNull(message, "message"), Objects.requireNonNull(cause, "cause"));
    }

    /**
     * Creates a storage exception wrapping the underlying backend or serialization failure cause.
     */
    public StorageException(final @NotNull Throwable cause) {
        super(Objects.requireNonNull(cause, "cause"));
    }
}
