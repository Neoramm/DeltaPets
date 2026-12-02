package io.github.neoramm.deltapets.core.module;

import io.github.neoramm.deltapets.api.DeltaPetsAPI;
import io.github.neoramm.deltapets.api.module.FeatureModule;
import io.github.neoramm.deltapets.api.scheduler.SchedulerAdapter;
import io.github.neoramm.deltapets.api.storage.SchemaMigration;
import io.github.neoramm.deltapets.api.trigger.PetKeys;
import io.github.neoramm.deltapets.api.trigger.PetTriggerTypes;
import io.github.neoramm.deltapets.core.config.ModulesConfig;
import io.github.neoramm.deltapets.core.registry.ProviderRegistry;
import io.github.neoramm.deltapets.storage.spi.SerializerRegistry;
import io.github.neoramm.triggerengine.core.runtime.TriggerEngine;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;
import org.slf4j.Logger;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Coordinates lazy discovery, DAG validation, topological startup/shutdown, and clean hot reloads of modules.
 */
public final class ModuleLifecycleManager {

  private final DeltaPetsAPI api;
  private final Path dataDirectory;
  private final Logger logger;
  private final SchedulerAdapter scheduler;
  private final SerializerRegistry serializerRegistry;
  private final TickStageSink tickStageSink;
  private final ModuleServiceRegistry serviceRegistry;
  private final @Nullable ProviderRegistry providerRegistry;
  private final Consumer<String> extensionCleaner;
  private final Supplier<ReactiveBindings> reactiveBindingsSupplier;

  private final Map<String, ModuleDescriptor> descriptors = new LinkedHashMap<>();
  private final Map<String, ActiveEntry> activeById = new LinkedHashMap<>();
  private final List<ActiveEntry> activeOrder = new ArrayList<>();
  private volatile Set<String> activeModuleIds = Set.of();

  /**
   * Creates a lifecycle manager wired to core runtime registries and cleanup callbacks.
   */
  public ModuleLifecycleManager(
    final @NotNull DeltaPetsAPI api,
    final @NotNull Path dataDirectory,
    final @NotNull Logger logger,
    final @NotNull SchedulerAdapter scheduler,
    final @NotNull SerializerRegistry serializerRegistry,
    final @NotNull TickStageSink tickStageSink,
    final @NotNull ModuleServiceRegistry serviceRegistry,
    final @NotNull Consumer<String> extensionCleaner,
    final @NotNull Supplier<ReactiveBindings> reactiveBindingsSupplier
  ) {
    this(
      api,
      dataDirectory,
      logger,
      scheduler,
      serializerRegistry,
      tickStageSink,
      serviceRegistry,
      null,
      extensionCleaner,
      reactiveBindingsSupplier
    );
  }

  /**
   * Creates a lifecycle manager wired to core runtime registries including provider cleanup.
   */
  public ModuleLifecycleManager(
    final @NotNull DeltaPetsAPI api,
    final @NotNull Path dataDirectory,
    final @NotNull Logger logger,
    final @NotNull SchedulerAdapter scheduler,
    final @NotNull SerializerRegistry serializerRegistry,
    final @NotNull TickStageSink tickStageSink,
    final @NotNull ModuleServiceRegistry serviceRegistry,
    final @Nullable ProviderRegistry providerRegistry,
    final @NotNull Consumer<String> extensionCleaner,
    final @NotNull Supplier<ReactiveBindings> reactiveBindingsSupplier
  ) {
    this.api = Objects.requireNonNull(api, "api");
    this.dataDirectory = Objects.requireNonNull(dataDirectory, "dataDirectory");
    this.logger = Objects.requireNonNull(logger, "logger");
    this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    this.serializerRegistry = Objects.requireNonNull(serializerRegistry, "serializerRegistry");
    this.tickStageSink = Objects.requireNonNull(tickStageSink, "tickStageSink");
    this.serviceRegistry = Objects.requireNonNull(serviceRegistry, "serviceRegistry");
    this.providerRegistry = providerRegistry;
    this.extensionCleaner = Objects.requireNonNull(extensionCleaner, "extensionCleaner");
    this.reactiveBindingsSupplier = Objects.requireNonNull(reactiveBindingsSupplier, "reactiveBindingsSupplier");
  }

  /**
   * Registers a lazy module descriptor prior to configuration filtering and startup.
   */
  public synchronized void register(final @NotNull ModuleDescriptor descriptor) {
    Objects.requireNonNull(descriptor, "descriptor");
    if (descriptors.putIfAbsent(descriptor.id(), descriptor) != null) {
      throw new IllegalStateException("Duplicate module descriptor registered for '" + descriptor.id() + "'");
    }
  }

  /**
   * Registers a lazy module factory under {@code id} with the specified required dependencies.
   */
  public void register(
    final @NotNull String id,
    final @NotNull Set<String> dependencies,
    final @NotNull Supplier<FeatureModule> factory
  ) {
    register(ModuleDescriptor.of(id, dependencies, factory));
  }

  /**
   * Resolves enabled modules from {@code config}, instantiates only enabled ones, and returns their instances.
   */
  public synchronized @NotNull @Unmodifiable List<FeatureModule> prepare(final @NotNull ModulesConfig config) {
    Objects.requireNonNull(config, "config");
    if (!activeOrder.isEmpty()) {
      throw new IllegalStateException("Cannot prepare modules while other modules are already active");
    }
    final DependencyGraphValidator.Resolution<ModuleDescriptor> plan = resolvePlan(config);
    final List<ModuleDescriptor> order = plan.enableOrder();
    if (order.isEmpty()) return List.of();
    final List<FeatureModule> instantiated = new ArrayList<>(order.size());
    for (int i = 0; i < order.size(); i++) instantiated.add(instantiateAndVerify(order.get(i)));
    return List.copyOf(instantiated);
  }

  /**
   * Collects schema migrations solely from the supplied instantiated active modules.
   */
  public @NotNull @Unmodifiable List<SchemaMigration> collectMigrations(
    final @NotNull List<FeatureModule> activeModules
  ) {
    Objects.requireNonNull(activeModules, "activeModules");
    if (activeModules.isEmpty()) return List.of();
    final List<SchemaMigration> migrations = new ArrayList<>();
    for (int i = 0; i < activeModules.size(); i++) migrations.addAll(activeModules.get(i).migrations());
    return List.copyOf(migrations);
  }

  /**
   * Filters, validates, instantiates, and enables all active modules defined in {@code config}.
   */
  public synchronized void enableAll(final @NotNull ModulesConfig config) {
    final List<FeatureModule> modules = prepare(config);
    enablePrepared(modules);
  }

  /**
   * Enables a previously prepared topological list of instantiated modules and recompiles the tick pipeline.
   */
  public synchronized void enablePrepared(final @NotNull List<FeatureModule> preparedModules) {
    Objects.requireNonNull(preparedModules, "preparedModules");
    if (!activeOrder.isEmpty()) {
      throw new IllegalStateException("Cannot enable prepared modules while modules are already active");
    }
    if (preparedModules.isEmpty()) {
      activeModuleIds = Set.of();
      tickStageSink.recompile();
      return;
    }
    final Set<String> targetIds = new LinkedHashSet<>(preparedModules.size() * 2);
    for (int i = 0; i < preparedModules.size(); i++) targetIds.add(preparedModules.get(i).id());
    activeModuleIds = Collections.unmodifiableSet(targetIds);

    final ReactiveBindings reactive = resolveReactiveBindings();
    final List<ActiveEntry> newlyEnabled = new ArrayList<>(preparedModules.size());
    try {
      for (int i = 0; i < preparedModules.size(); i++) {
        final ActiveEntry entry = enableSingleModule(preparedModules.get(i), reactive, newlyEnabled);
        activeOrder.add(entry);
      }
      tickStageSink.recompile();
    } catch (final RuntimeException | Error failure) {
      rollbackNewlyEnabled(newlyEnabled);
      activeModuleIds = Set.of();
      tickStageSink.recompile();
      throw failure;
    }
  }

  /**
   * Disables all active modules in reverse topological order and cleans their contexts and extensions.
   */
  public synchronized void disableAll() {
    if (activeOrder.isEmpty()) {
      activeModuleIds = Set.of();
      tickStageSink.recompile();
      return;
    }
    for (int i = activeOrder.size() - 1; i >= 0; i--) disableEntry(activeOrder.get(i));
    activeOrder.clear();
    activeById.clear();
    activeModuleIds = Set.of();
    tickStageSink.recompile();
  }

  /**
   * Resolves and instantiates modules newly added by {@code newConfig} prior to executing migrations and reload.
   */
  public synchronized @NotNull PreparedReload prepareReload(final @NotNull ModulesConfig newConfig) {
    Objects.requireNonNull(newConfig, "newConfig");
    final DependencyGraphValidator.Resolution<ModuleDescriptor> newPlan = resolvePlan(newConfig);
    final List<ModuleDescriptor> nextOrder = newPlan.enableOrder();
    final Map<String, FeatureModule> preparedMap = new LinkedHashMap<>();
    final List<FeatureModule> newlyAdded = new ArrayList<>();
    for (int i = 0; i < nextOrder.size(); i++) {
      final ModuleDescriptor descriptor = nextOrder.get(i);
      if (activeById.containsKey(descriptor.id())) continue;
      final FeatureModule module = instantiateAndVerify(descriptor);
      preparedMap.put(descriptor.id(), module);
      newlyAdded.add(module);
    }
    return new PreparedReload(
      nextOrder,
      Collections.unmodifiableMap(preparedMap),
      List.copyOf(newlyAdded)
    );
  }

  /**
   * Hot-reloads module state against {@code newConfig}, disabling removed modules and starting newly enabled ones.
   */
  public synchronized void reload(final @NotNull ModulesConfig newConfig) {
    reload(prepareReload(newConfig));
  }

  /**
   * Applies a previously prepared hot-reload plan, reusing instantiated newly added modules.
   */
  public synchronized void reload(final @NotNull PreparedReload prepared) {
    Objects.requireNonNull(prepared, "prepared");
    final List<ModuleDescriptor> nextOrder = prepared.enableOrder();
    final Set<String> nextIds = new LinkedHashSet<>(nextOrder.size() * 2);
    for (int i = 0; i < nextOrder.size(); i++) nextIds.add(nextOrder.get(i).id());

    for (int i = activeOrder.size() - 1; i >= 0; i--) {
      final ActiveEntry entry = activeOrder.get(i);
      if (!nextIds.contains(entry.module().id())) {
        disableEntry(entry);
        activeById.remove(entry.module().id());
        activeOrder.remove(i);
      }
    }

    final Set<String> mergedIds = new LinkedHashSet<>(activeById.keySet());
    mergedIds.addAll(nextIds);
    activeModuleIds = Collections.unmodifiableSet(mergedIds);

    final ReactiveBindings reactive = resolveReactiveBindings();
    final List<ActiveEntry> newlyEnabled = new ArrayList<>();
    try {
      for (int i = 0; i < nextOrder.size(); i++) {
        final ModuleDescriptor descriptor = nextOrder.get(i);
        if (activeById.containsKey(descriptor.id())) continue;
        final FeatureModule preInstantiated = prepared.newById().get(descriptor.id());
        final FeatureModule module = preInstantiated != null ? preInstantiated : instantiateAndVerify(descriptor);
        enableSingleModule(module, reactive, newlyEnabled);
      }
      activeOrder.clear();
      for (int i = 0; i < nextOrder.size(); i++) activeOrder.add(activeById.get(nextOrder.get(i).id()));
      activeModuleIds = Collections.unmodifiableSet(nextIds);
      tickStageSink.recompile();
    } catch (final RuntimeException | Error failure) {
      rollbackNewlyEnabled(newlyEnabled);
      final Set<String> remainingIds = new LinkedHashSet<>(activeById.keySet());
      activeModuleIds = Collections.unmodifiableSet(remainingIds);
      tickStageSink.recompile();
      throw failure;
    }
  }

  /**
   * Returns an immutable set of all currently active module identifiers.
   */
  public @NotNull @Unmodifiable Set<String> activeModules() {
    return activeModuleIds;
  }

  /**
   * Checks whether {@code moduleId} is currently active in this lifecycle manager.
   */
  public boolean isModuleEnabled(final @NotNull String moduleId) {
    Objects.requireNonNull(moduleId, "moduleId");
    return activeModuleIds.contains(moduleId);
  }

  /**
   * Returns an unmodifiable snapshot of active module instances in topological enable order.
   */
  public synchronized @NotNull @Unmodifiable List<FeatureModule> activeModuleInstances() {
    if (activeOrder.isEmpty()) return List.of();
    final List<FeatureModule> list = new ArrayList<>(activeOrder.size());
    for (int i = 0; i < activeOrder.size(); i++) list.add(activeOrder.get(i).module());
    return List.copyOf(list);
  }

  /**
   * Looks up a service instance registered by any active module.
   */
  public <T> @Nullable T findService(final @NotNull Class<T> serviceType) {
    return serviceRegistry.find(serviceType);
  }

  private DependencyGraphValidator.Resolution<ModuleDescriptor> resolvePlan(final ModulesConfig config) {
    final Set<String> enabled = new LinkedHashSet<>();
    for (final String id : descriptors.keySet()) {
      if (config.isModuleEnabled(id)) enabled.add(id);
    }
    for (final String enabledId : config.enabledModules()) enabled.add(enabledId);
    return DependencyGraphValidator.resolveDescriptors(descriptors.values(), enabled);
  }

  private FeatureModule instantiateAndVerify(final ModuleDescriptor descriptor) {
    final FeatureModule module = Objects.requireNonNull(
      descriptor.factory().get(),
      "Module factory for '" + descriptor.id() + "' returned null"
    );
    if (!descriptor.id().equals(module.id())) {
      throw new IllegalStateException(
        "Module factory id mismatch: expected '" + descriptor.id() + "' but got '" + module.id() + "'"
      );
    }
    if (!descriptor.dependencies().equals(module.dependencies())) {
      throw new IllegalStateException(
        "Module dependencies mismatch for '" + descriptor.id() + "': descriptor="
          + descriptor.dependencies() + ", instance=" + module.dependencies()
      );
    }
    return module;
  }

  private ActiveEntry enableSingleModule(
    final FeatureModule module,
    final ReactiveBindings reactive,
    final List<ActiveEntry> newlyEnabled
  ) {
    final CoreModuleContext context = createContext(module.id(), reactive);
    try {
      module.onEnable(context);
    } catch (final RuntimeException | Error failure) {
      context.cleanup();
      extensionCleaner.accept(module.id());
      throw failure;
    }
    final ActiveEntry entry = new ActiveEntry(module, context);
    newlyEnabled.add(entry);
    activeById.put(module.id(), entry);
    return entry;
  }

  private ReactiveBindings resolveReactiveBindings() {
    return Objects.requireNonNullElse(reactiveBindingsSupplier.get(), ReactiveBindings.NONE);
  }

  private CoreModuleContext createContext(final String moduleId, final ReactiveBindings ignoredReactive) {
    return new CoreModuleContext(
      moduleId,
      api,
      dataDirectory,
      logger,
      scheduler,
      this::isModuleEnabled,
      serviceRegistry,
      tickStageSink,
      serializerRegistry,
      providerRegistry,
      reactiveBindingsSupplier
    );
  }

  private void disableEntry(final ActiveEntry entry) {
    final String moduleId = entry.module().id();
    try {
      entry.module().onDisable();
    } catch (final RuntimeException ex) {
      logger.error("Failed to disable module '{}'", moduleId, ex);
    } finally {
      entry.context().cleanup();
      extensionCleaner.accept(moduleId);
    }
  }

  private void rollbackNewlyEnabled(final List<ActiveEntry> newlyEnabled) {
    for (int i = newlyEnabled.size() - 1; i >= 0; i--) {
      final ActiveEntry entry = newlyEnabled.get(i);
      disableEntry(entry);
      activeById.remove(entry.module().id());
      activeOrder.remove(entry);
    }
  }

  /**
   * Optional reactive trigger engine references injected into active module contexts.
   */
  public record ReactiveBindings(
    @Nullable TriggerEngine engine,
    @Nullable PetKeys petKeys,
    @Nullable PetTriggerTypes petTriggerTypes
  ) {

    /**
     * Empty bindings indicating the reactive trigger engine is disabled.
     */
    public static final ReactiveBindings NONE = new ReactiveBindings(null, null, null);
  }

  /**
   * Pre-instantiated hot-reload plan separating newly added modules for migration before enabling.
   */
  public record PreparedReload(
    @NotNull @Unmodifiable List<ModuleDescriptor> enableOrder,
    @NotNull @Unmodifiable Map<String, FeatureModule> newById,
    @NotNull @Unmodifiable List<FeatureModule> newModules
  ) {
  }

  private record ActiveEntry(FeatureModule module, CoreModuleContext context) {
  }
}
