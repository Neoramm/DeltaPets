package io.github.neoramm.deltapets.api.render;

import io.github.neoramm.deltapets.api.model.PetRenderBackend;
import org.jetbrains.annotations.NotNull;

/**
 * Factory creating {@link PetRenderer} instances for one or more supported rendering backends.
 */
public interface PetRendererFactory {

  /**
   * Returns the unique identifier of this renderer factory.
   */
  @NotNull String id();

  /**
   * Checks whether this factory can instantiate renderers for the specified rendering backend.
   */
  boolean supports(final @NotNull PetRenderBackend backend);

  /**
   * Creates a new {@link PetRenderer} configured for the supplied creation context.
   */
  @NotNull PetRenderer create(final @NotNull RenderContext context);
}
