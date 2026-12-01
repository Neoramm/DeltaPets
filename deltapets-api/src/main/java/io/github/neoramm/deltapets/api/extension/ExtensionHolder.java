package io.github.neoramm.deltapets.api.extension;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Sparse storage container allowing active modules to attach typed domain state on demand.
 */
public interface ExtensionHolder {

  /**
   * Retrieves the typed extension attached under {@code key}, or {@code null} if absent.
   */
  <T> @Nullable T extension(final @NotNull ExtensionKey<T> key);

  /**
   * Attaches or replaces the extension value under {@code key}, returning the previous value or {@code null}.
   */
  <T> @Nullable T setExtension(final @NotNull ExtensionKey<T> key, final @Nullable T value);

  /**
   * Checks whether a non-null extension value is currently attached for {@code key}.
   */
  boolean hasExtension(final @NotNull ExtensionKey<?> key);

  /**
   * Detaches every extension owned by the given module so its memory can be reclaimed on disable.
   */
  void clearModuleExtensions(final @NotNull String moduleId);
}
