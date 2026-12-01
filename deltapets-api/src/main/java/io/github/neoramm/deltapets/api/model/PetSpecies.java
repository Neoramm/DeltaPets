package io.github.neoramm.deltapets.api.model;

import io.github.neoramm.deltapets.api.extension.ExtensionHolder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Immutable catalog definition describing a configured pet species.
 */
public interface PetSpecies extends ExtensionHolder {

  /**
   * Returns the unique catalog identifier of this pet species.
   */
  @NotNull String id();

  /**
   * Returns the formatted display name shown in UIs and default nameplates.
   */
  @NotNull String displayName();

  /**
   * Returns the catalog grouping category for filtering and menus.
   */
  @NotNull String category();

  /**
   * Returns the default behavioral archetype assigned to instances of this species.
   */
  @NotNull PetArchetype defaultArchetype();

  /**
   * Returns the default rarity tier identifier assigned when spawning this species.
   */
  @NotNull String defaultRarityId();

  /**
   * Returns the permission node required to summon or use this species, or {@code null} if unrestricted.
   */
  @Nullable String permission();

  /**
   * Checks whether pets of this species may be packaged and traded between players.
   */
  boolean isTradeable();

  /**
   * Returns the rendering, animation, and physics specification for this species.
   */
  @NotNull RenderDefinition render();

  /**
   * Returns the UI icon, hologram, trail, and skin metadata for this species.
   */
  @NotNull VisualDefinition visuals();
}
