package io.github.neoramm.deltapets.api.render;

import io.github.neoramm.deltapets.api.model.ActivePet;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Adapter detecting Bedrock clients and substituting compatible pet visuals for them.
 */
public interface BedrockFallbackBridge {

  /**
   * Checks whether the specified player is connected through a Bedrock Edition client.
   */
  boolean isBedrockPlayer(final @NotNull UUID playerUuid);

  /**
   * Applies a Bedrock-compatible visual representation of {@code pet} for the target viewer.
   */
  void applyFallback(final @NotNull ActivePet pet, final @NotNull UUID bedrockViewerUuid);
}
