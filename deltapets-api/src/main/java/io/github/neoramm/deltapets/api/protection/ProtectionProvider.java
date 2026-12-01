package io.github.neoramm.deltapets.api.protection;

import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * External region or claim integration checking whether a pet action is permitted at a location.
 */
public interface ProtectionProvider {

  /**
   * Returns the unique identifier of this protection plugin integration.
   */
  @NotNull String id();

  /**
   * Checks whether the pet action represented by {@code flag} is permitted at the specified coordinates.
   */
  boolean isAllowed(
    final @NotNull UUID playerUuid,
    final @NotNull String worldName,
    final double x,
    final double y,
    final double z,
    final @NotNull PetRegionFlag flag
  );
}
