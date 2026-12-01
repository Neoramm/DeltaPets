package io.github.neoramm.deltapets.api.storage;

import io.github.neoramm.deltapets.api.extension.ExtensionKey;
import org.jetbrains.annotations.NotNull;

/**
 * Sparse binary codec for persisting and transferring optional module extension state.
 */
public interface ModuleDataSerializer<T> {

  /**
   * Returns the extension key whose typed state this codec serializes.
   */
  @NotNull ExtensionKey<T> key();

  /**
   * Returns true when the state matches defaults and should be omitted from persisted payloads.
   */
  boolean isDefault(final @NotNull T value);

  /**
   * Encodes the extension state value into a compact binary payload for persistence or transfer.
   */
  byte[] serialize(final @NotNull T value);

  /**
   * Decodes a persisted binary payload back into the typed module extension value.
   */
  @NotNull T deserialize(final byte[] payload);
}
