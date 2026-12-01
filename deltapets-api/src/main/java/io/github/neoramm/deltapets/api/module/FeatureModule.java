package io.github.neoramm.deltapets.api.module;

import io.github.neoramm.deltapets.api.storage.SchemaMigration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.List;
import java.util.Set;

/**
 * Pluggable feature module declaring dependencies, schema migrations, and lifecycle callbacks.
 */
public interface FeatureModule {

  /**
   * Returns the unique identifier used to register and configure this module.
   */
  @NotNull String id();

  /**
   * Returns an unmodifiable set of module identifiers that must be enabled before this module.
   */
  @NotNull
  @Unmodifiable
  Set<String> dependencies();

  /**
   * Returns an unmodifiable set of external plugin or hook identifiers this module integrates with optionally.
   */
  @NotNull
  @Unmodifiable
  Set<String> optionalHooks();

  /**
   * Returns an unmodifiable list of schema migrations required when this module is active.
   */
  @NotNull
  @Unmodifiable
  List<SchemaMigration> migrations();

  /**
   * Initializes module services, tick stages, serializers, and listeners using the provided context.
   */
  void onEnable(final @NotNull ModuleContext context);

  /**
   * Releases resources and shuts down active state when the module is disabled.
   */
  void onDisable();
}
