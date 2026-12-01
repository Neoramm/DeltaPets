package io.github.neoramm.deltapets.api.progression;

import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.XpSourceType;
import org.jetbrains.annotations.NotNull;

/**
 * Modifier hook scaling experience gained by an active pet from a specific source.
 */
public interface XpSourceAdapter {

  /**
   * Returns the unique identifier of this experience source adapter.
   */
  @NotNull String id();

  /**
   * Returns the evaluation priority order relative to other experience adapters.
   */
  int priority();

  /**
   * Computes the experience multiplier applied to {@code pet} for gains from {@code source}.
   */
  double multiplier(final @NotNull ActivePet pet, final @NotNull XpSourceType source);
}
