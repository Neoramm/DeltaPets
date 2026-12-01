package io.github.neoramm.deltapets.api.integration;

import io.github.neoramm.deltapets.api.model.ActivePet;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Placeholder resolver exposing player and active pet values to external placeholder engines.
 */
public interface PetPlaceholderProvider {

  /**
   * Returns the placeholder namespace prefix handled by this provider.
   */
  @NotNull String prefix();

  /**
   * Resolves a placeholder identifier for the player and optional primary pet, or {@code null} if unsupported.
   */
  @Nullable String resolve(
    final @NotNull UUID playerUuid,
    final @Nullable ActivePet primaryPet,
    final @NotNull String identifier
  );
}
