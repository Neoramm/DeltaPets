package io.github.neoramm.deltapets.api.module;

import io.github.neoramm.deltapets.api.DeltaPetsAPI;
import io.github.neoramm.deltapets.api.scheduler.SchedulerAdapter;
import io.github.neoramm.deltapets.api.storage.ModuleDataSerializer;
import io.github.neoramm.deltapets.api.tick.PetTickStage;
import io.github.neoramm.deltapets.api.trigger.PetKeys;
import io.github.neoramm.deltapets.api.trigger.PetTriggerTypes;
import io.github.neoramm.triggerengine.core.runtime.TriggerEngine;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.nio.file.Path;

/**
 * Lifecycle context supplied to a feature module when enabling, exposing core services and registration hooks.
 */
public interface ModuleContext {

  /**
   * Returns the public DeltaPets API entry point for querying pets and registering providers.
   */
  @NotNull DeltaPetsAPI api();

  /**
   * Returns the base plugin data directory for resolving module configuration and storage files.
   */
  @NotNull Path dataDirectory();

  /**
   * Returns the logger assigned to this module lifecycle.
   */
  @NotNull Logger logger();

  /**
   * Returns the region-aware scheduler adapter for global, async, entity, and location tasks.
   */
  @NotNull SchedulerAdapter scheduler();

  /**
   * Returns the reactive trigger engine instance, or {@code null} when triggers are unavailable.
   */
  @Nullable TriggerEngine triggerEngine();

  /**
   * Returns the registered pet trigger context keys, or {@code null} when triggers are unavailable.
   */
  @Nullable PetKeys petKeys();

  /**
   * Returns the registered pet trigger types, or {@code null} when triggers are unavailable.
   */
  @Nullable PetTriggerTypes petTriggerTypes();

  /**
   * Checks whether the specified feature module is enabled in the current runtime.
   */
  boolean isModuleEnabled(final @NotNull String moduleId);

  /**
   * Exposes a module service implementation under {@code serviceType} for other modules to consume.
   */
  <T> void registerService(final @NotNull Class<T> serviceType, final @NotNull T service);

  /**
   * Looks up a registered module service by type, or returns {@code null} if not registered.
   */
  <T> @Nullable T findService(final @NotNull Class<T> serviceType);

  /**
   * Registers a per-tick pet stage with the specified execution priority.
   */
  void registerTickStage(final @NotNull PetTickStage stage, final int priority);

  /**
   * Registers a binary serializer for persisting and transferring this module's extension data.
   */
  <T> void registerSerializer(final @NotNull ModuleDataSerializer<T> serializer);
}
