package io.github.neoramm.deltapets.core.model;

import io.github.neoramm.deltapets.api.extension.ExtensionKey;
import io.github.neoramm.deltapets.api.model.PetArchetype;
import io.github.neoramm.deltapets.api.model.PetSpecies;
import io.github.neoramm.deltapets.api.model.RenderDefinition;
import io.github.neoramm.deltapets.api.model.VisualDefinition;
import io.github.neoramm.deltapets.core.config.PetCatalogLoader;
import io.github.neoramm.deltapets.core.extension.SparseExtensionMap;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Runtime catalog species definition combining immutable configuration data with sparse module extensions.
 */
public final class CorePetSpecies implements PetSpecies {

  private volatile PetCatalogLoader.SpeciesDefinition definition;
  private final SparseExtensionMap extensions = new SparseExtensionMap();

  /**
   * Creates a runtime species instance wrapping a parsed catalog definition.
   */
  public CorePetSpecies(final @NotNull PetCatalogLoader.SpeciesDefinition definition) {
    this.definition = Objects.requireNonNull(definition, "definition");
  }

  /**
   * Returns the immutable catalog definition backing this species.
   */
  public @NotNull PetCatalogLoader.SpeciesDefinition definition() {
    return definition;
  }

  /**
   * Atomically refreshes the catalog definition while preserving active module extensions.
   */
  public void updateDefinition(final @NotNull PetCatalogLoader.SpeciesDefinition definition) {
    this.definition = Objects.requireNonNull(definition, "definition");
  }

  /**
   * Creates a runtime species instance directly from explicit catalog attributes.
   */
  public CorePetSpecies(
    final @NotNull String id,
    final @NotNull String displayName,
    final @NotNull String category,
    final @NotNull PetArchetype defaultArchetype,
    final @NotNull String defaultRarityId,
    final @Nullable String permission,
    final boolean tradeable,
    final @NotNull RenderDefinition render,
    final @NotNull VisualDefinition visuals
  ) {
    this(new PetCatalogLoader.SpeciesDefinition(
      id,
      displayName,
      category,
      defaultArchetype,
      defaultRarityId,
      permission,
      tradeable,
      render,
      visuals
    ));
  }

  @Override
  public @NotNull String id() {
    return definition.id();
  }

  @Override
  public @NotNull String displayName() {
    return definition.displayName();
  }

  @Override
  public @NotNull String category() {
    return definition.category();
  }

  @Override
  public @NotNull PetArchetype defaultArchetype() {
    return definition.defaultArchetype();
  }

  @Override
  public @NotNull String defaultRarityId() {
    return definition.defaultRarityId();
  }

  @Override
  public @Nullable String permission() {
    return definition.permission();
  }

  @Override
  public boolean isTradeable() {
    return definition.tradeable();
  }

  @Override
  public @NotNull RenderDefinition render() {
    return definition.render();
  }

  @Override
  public @NotNull VisualDefinition visuals() {
    return definition.visuals();
  }

  @Override
  public <T> @Nullable T extension(final @NotNull ExtensionKey<T> key) {
    return extensions.extension(key);
  }

  @Override
  public <T> @Nullable T setExtension(final @NotNull ExtensionKey<T> key, final @Nullable T value) {
    return extensions.setExtension(key, value);
  }

  @Override
  public boolean hasExtension(final @NotNull ExtensionKey<?> key) {
    return extensions.hasExtension(key);
  }

  @Override
  public void clearModuleExtensions(final @NotNull String moduleId) {
    extensions.clearModuleExtensions(moduleId);
  }

  /**
   * Indicates whether this species currently allocates internal storage for module extensions.
   */
  public boolean hasAllocatedExtensions() {
    return extensions.isStorageAllocated();
  }
}
