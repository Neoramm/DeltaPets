package io.github.neoramm.deltapets.api.extension;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Typed attachment key owned by an optional module for sparse domain state.
 */
public record ExtensionKey<T>(@NotNull String moduleId, @NotNull String key, @NotNull Class<T> type) {

  /**
   * Validates that the owning module identifier, extension key, and value type are non-blank and non-null.
   */
  public ExtensionKey {
    Objects.requireNonNull(moduleId, "moduleId");
    Objects.requireNonNull(key, "key");
    Objects.requireNonNull(type, "type");
    if (moduleId.isBlank()) throw new IllegalArgumentException("moduleId must not be blank");
    if (key.isBlank()) throw new IllegalArgumentException("key must not be blank");
  }
}
