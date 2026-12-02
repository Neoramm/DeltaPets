package io.github.neoramm.deltapets.core.module;

import io.github.neoramm.deltapets.api.DeltaPetsAPI;
import io.github.neoramm.deltapets.api.module.ModuleContext;
import io.github.neoramm.deltapets.api.scheduler.ScheduledTaskHandle;
import io.github.neoramm.deltapets.api.scheduler.SchedulerAdapter;
import io.github.neoramm.deltapets.api.storage.ModuleDataSerializer;
import io.github.neoramm.deltapets.api.tick.PetTickStage;
import io.github.neoramm.deltapets.api.trigger.PetKeys;
import io.github.neoramm.deltapets.api.trigger.PetTriggerTypes;
import io.github.neoramm.deltapets.core.registry.ProviderRegistry;
import io.github.neoramm.deltapets.core.runtime.CoreDeltaPetsAPI;
import io.github.neoramm.deltapets.storage.spi.SerializerRegistry;
import io.github.neoramm.triggerengine.core.runtime.TriggerEngine;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Isolated per-module execution context tracking registered services, serializers, tick stages, and tasks.
 */
public final class CoreModuleContext implements ModuleContext {

  private final String moduleId;
  private final DeltaPetsAPI api;
  private final Path dataDirectory;
  private final Logger logger;
  private final ScopedSchedulerAdapter scopedScheduler;
  private final Predicate<String> moduleEnabledCheck;
  private final ModuleServiceRegistry serviceRegistry;
  private final TickStageSink tickStageSink;
  private final SerializerRegistry serializerRegistry;
  private final @Nullable ProviderRegistry providerRegistry;
  private final Supplier<ModuleLifecycleManager.ReactiveBindings> reactiveBindingsSupplier;
  private volatile boolean active = true;

  /**
   * Creates an isolated context binding module registrations to {@code moduleId} for automatic cleanup.
   */
  public CoreModuleContext(
    final @NotNull String moduleId,
    final @NotNull DeltaPetsAPI api,
    final @NotNull Path dataDirectory,
    final @NotNull Logger logger,
    final @NotNull SchedulerAdapter scheduler,
    final @NotNull Predicate<String> moduleEnabledCheck,
    final @NotNull ModuleServiceRegistry serviceRegistry,
    final @NotNull TickStageSink tickStageSink,
    final @NotNull SerializerRegistry serializerRegistry,
    final @Nullable TriggerEngine triggerEngine,
    final @Nullable PetKeys petKeys,
    final @Nullable PetTriggerTypes petTriggerTypes
  ) {
    this(
      moduleId,
      api,
      dataDirectory,
      logger,
      scheduler,
      moduleEnabledCheck,
      serviceRegistry,
      tickStageSink,
      serializerRegistry,
      null,
      fixedBindings(triggerEngine, petKeys, petTriggerTypes)
    );
  }

  /**
   * Creates an isolated context with provider cleanup and dynamic reactive bindings lookup.
   */
  public CoreModuleContext(
    final @NotNull String moduleId,
    final @NotNull DeltaPetsAPI api,
    final @NotNull Path dataDirectory,
    final @NotNull Logger logger,
    final @NotNull SchedulerAdapter scheduler,
    final @NotNull Predicate<String> moduleEnabledCheck,
    final @NotNull ModuleServiceRegistry serviceRegistry,
    final @NotNull TickStageSink tickStageSink,
    final @NotNull SerializerRegistry serializerRegistry,
    final @Nullable ProviderRegistry providerRegistry,
    final @NotNull Supplier<ModuleLifecycleManager.ReactiveBindings> reactiveBindingsSupplier
  ) {
    this.moduleId = Objects.requireNonNull(moduleId, "moduleId");
    if (moduleId.isBlank()) throw new IllegalArgumentException("moduleId must not be blank");
    final DeltaPetsAPI rawApi = Objects.requireNonNull(api, "api");
    this.api = rawApi instanceof final CoreDeltaPetsAPI coreApi
      ? coreApi.scopedToModule(moduleId, this::requireActive)
      : rawApi;
    this.dataDirectory = Objects.requireNonNull(dataDirectory, "dataDirectory");
    this.logger = Objects.requireNonNull(logger, "logger");
    this.scopedScheduler = new ScopedSchedulerAdapter(Objects.requireNonNull(scheduler, "scheduler"));
    this.moduleEnabledCheck = Objects.requireNonNull(moduleEnabledCheck, "moduleEnabledCheck");
    this.serviceRegistry = Objects.requireNonNull(serviceRegistry, "serviceRegistry");
    this.tickStageSink = Objects.requireNonNull(tickStageSink, "tickStageSink");
    this.serializerRegistry = Objects.requireNonNull(serializerRegistry, "serializerRegistry");
    this.providerRegistry = providerRegistry;
    this.reactiveBindingsSupplier = Objects.requireNonNull(
      reactiveBindingsSupplier,
      "reactiveBindingsSupplier"
    );
  }

  private static Supplier<ModuleLifecycleManager.ReactiveBindings> fixedBindings(
    final @Nullable TriggerEngine triggerEngine,
    final @Nullable PetKeys petKeys,
    final @Nullable PetTriggerTypes petTriggerTypes
  ) {
    final ModuleLifecycleManager.ReactiveBindings fixed = new ModuleLifecycleManager.ReactiveBindings(
      triggerEngine,
      petKeys,
      petTriggerTypes
    );
    return () -> fixed;
  }

  @Override
  public @NotNull DeltaPetsAPI api() {
    return api;
  }

  @Override
  public @NotNull Path dataDirectory() {
    return dataDirectory;
  }

  @Override
  public @NotNull Logger logger() {
    return logger;
  }

  @Override
  public @NotNull SchedulerAdapter scheduler() {
    return scopedScheduler;
  }

  @Override
  public @Nullable TriggerEngine triggerEngine() {
    return active ? reactiveBindingsSupplier.get().engine() : null;
  }

  @Override
  public @Nullable PetKeys petKeys() {
    return active ? reactiveBindingsSupplier.get().petKeys() : null;
  }

  @Override
  public @Nullable PetTriggerTypes petTriggerTypes() {
    return active ? reactiveBindingsSupplier.get().petTriggerTypes() : null;
  }

  @Override
  public boolean isModuleEnabled(final @NotNull String moduleId) {
    Objects.requireNonNull(moduleId, "moduleId");
    return moduleEnabledCheck.test(moduleId);
  }

  @Override
  public <T> void registerService(final @NotNull Class<T> serviceType, final @NotNull T service) {
    requireActive();
    serviceRegistry.register(moduleId, serviceType, service);
  }

  @Override
  public <T> @Nullable T findService(final @NotNull Class<T> serviceType) {
    return serviceRegistry.find(serviceType);
  }

  @Override
  public void registerTickStage(final @NotNull PetTickStage stage, final int priority) {
    Objects.requireNonNull(stage, "stage");
    requireActive();
    tickStageSink.registerStage(moduleId, stage, priority);
  }

  @Override
  public <T> void registerSerializer(final @NotNull ModuleDataSerializer<T> serializer) {
    Objects.requireNonNull(serializer, "serializer");
    requireActive();
    final String ownerId = serializer.key().moduleId();
    if (!moduleId.equals(ownerId)) {
      throw new IllegalArgumentException(
        "Module '" + moduleId + "' cannot register serializer owned by '" + ownerId + "'"
      );
    }
    serializerRegistry.register(serializer);
  }

  /**
   * Returns the identifier of the feature module bound to this context.
   */
  public @NotNull String moduleId() {
    return moduleId;
  }

  /**
   * Checks whether this module context is currently active and accepting registrations.
   */
  public boolean isActive() {
    return active;
  }

  /**
   * Releases all services, providers, tick stages, serializers, and scheduled tasks owned by this module.
   */
  public void cleanup() {
    active = false;
    scopedScheduler.cancelAll();
    tickStageSink.unregisterModule(moduleId);
    serializerRegistry.unregisterModule(moduleId);
    serviceRegistry.unregisterModule(moduleId);
    if (providerRegistry != null) providerRegistry.unregisterModule(moduleId);
  }

  int trackedTaskCount() {
    return scopedScheduler.trackedTasks.size();
  }

  private void requireActive() {
    if (!active) throw new IllegalStateException("Module context for '" + moduleId + "' is disabled");
  }

  private final class ScopedSchedulerAdapter implements SchedulerAdapter {

    private final SchedulerAdapter delegate;
    private final Set<TrackedTaskHandle> trackedTasks = ConcurrentHashMap.newKeySet();

    private ScopedSchedulerAdapter(final SchedulerAdapter delegate) {
      this.delegate = delegate;
    }

    @Override
    public boolean isFolia() {
      return delegate.isFolia();
    }

    @Override
    public @NotNull ScheduledTaskHandle runGlobal(final @NotNull Runnable task) {
      Objects.requireNonNull(task, "task");
      return trackOneShot(task, (wrapped, ignoredRetire) -> delegate.runGlobal(wrapped), null);
    }

    @Override
    public @NotNull ScheduledTaskHandle runGlobalLater(final @NotNull Runnable task, final long delayTicks) {
      Objects.requireNonNull(task, "task");
      return trackOneShot(task, (wrapped, ignoredRetire) -> delegate.runGlobalLater(wrapped, delayTicks), null);
    }

    @Override
    public @NotNull ScheduledTaskHandle runGlobalTimer(
      final @NotNull Runnable task,
      final long delayTicks,
      final long periodTicks
    ) {
      Objects.requireNonNull(task, "task");
      return trackRepeating(
        task,
        (wrapped, ignoredRetire) -> delegate.runGlobalTimer(wrapped, delayTicks, periodTicks),
        null
      );
    }

    @Override
    public @NotNull ScheduledTaskHandle runAsync(final @NotNull Runnable task) {
      Objects.requireNonNull(task, "task");
      return trackOneShot(task, (wrapped, ignoredRetire) -> delegate.runAsync(wrapped), null);
    }

    @Override
    public @NotNull ScheduledTaskHandle runAsyncLater(final @NotNull Runnable task, final long delayMillis) {
      Objects.requireNonNull(task, "task");
      return trackOneShot(task, (wrapped, ignoredRetire) -> delegate.runAsyncLater(wrapped, delayMillis), null);
    }

    @Override
    public @NotNull ScheduledTaskHandle runAsyncTimer(
      final @NotNull Runnable task,
      final long delayMillis,
      final long periodMillis
    ) {
      Objects.requireNonNull(task, "task");
      return trackRepeating(
        task,
        (wrapped, ignoredRetire) -> delegate.runAsyncTimer(wrapped, delayMillis, periodMillis),
        null
      );
    }

    @Override
    public @NotNull ScheduledTaskHandle runEntity(final @NotNull Entity entity, final @NotNull Runnable task) {
      return runEntity(entity, task, null);
    }

    @Override
    public @NotNull ScheduledTaskHandle runEntity(
      final @NotNull Entity entity,
      final @NotNull Runnable task,
      final @Nullable Runnable onRetired
    ) {
      Objects.requireNonNull(entity, "entity");
      Objects.requireNonNull(task, "task");
      return trackOneShot(task, (wrapped, retire) -> delegate.runEntity(entity, wrapped, retire), onRetired);
    }

    @Override
    public @NotNull ScheduledTaskHandle runEntityTimer(
      final @NotNull Entity entity,
      final @NotNull Runnable task,
      final long delayTicks,
      final long periodTicks,
      final @Nullable Runnable onRetired
    ) {
      Objects.requireNonNull(entity, "entity");
      Objects.requireNonNull(task, "task");
      return trackRepeating(
        task,
        (wrapped, retire) -> delegate.runEntityTimer(entity, wrapped, delayTicks, periodTicks, retire),
        onRetired
      );
    }

    @Override
    public @NotNull ScheduledTaskHandle runLocation(
      final @NotNull Location location,
      final @NotNull Runnable task
    ) {
      return runLocation(location, task, null);
    }

    @Override
    public @NotNull ScheduledTaskHandle runLocation(
      final @NotNull Location location,
      final @NotNull Runnable task,
      final @Nullable Runnable onRetired
    ) {
      Objects.requireNonNull(location, "location");
      Objects.requireNonNull(task, "task");
      return trackOneShot(task, (wrapped, retire) -> delegate.runLocation(location, wrapped, retire), onRetired);
    }

    @Override
    public boolean isOwnedByCurrentRegion(final @NotNull Location location) {
      return delegate.isOwnedByCurrentRegion(location);
    }

    private ScheduledTaskHandle trackOneShot(
      final Runnable task,
      final BiFunction<Runnable, Runnable, ScheduledTaskHandle> launcher,
      final @Nullable Runnable onRetired
    ) {
      return trackTask(task, true, launcher, onRetired);
    }

    private ScheduledTaskHandle trackRepeating(
      final Runnable task,
      final BiFunction<Runnable, Runnable, ScheduledTaskHandle> launcher,
      final @Nullable Runnable onRetired
    ) {
      return trackTask(task, false, launcher, onRetired);
    }

    private ScheduledTaskHandle trackTask(
      final Runnable task,
      final boolean oneShot,
      final BiFunction<Runnable, Runnable, ScheduledTaskHandle> launcher,
      final @Nullable Runnable onRetired
    ) {
      requireActive();
      final TrackedTaskHandle handle = new TrackedTaskHandle(trackedTasks);
      trackedTasks.add(handle);
      final Runnable retireAction = () -> {
        handle.markRetired();
        if (onRetired != null) onRetired.run();
      };
      final Runnable wrappedTask = oneShot
        ? () -> {
          try {
            if (active && !handle.isCancelled()) task.run();
          } finally {
            trackedTasks.remove(handle);
          }
        }
        : () -> {
          if (active && !handle.isCancelled()) task.run();
        };
      final ScheduledTaskHandle rawHandle;
      try {
        rawHandle = launcher.apply(wrappedTask, retireAction);
      } catch (final RuntimeException | Error failure) {
        trackedTasks.remove(handle);
        throw failure;
      }
      handle.bind(rawHandle);
      if (!active) handle.cancel();
      else if (rawHandle.isCancelled()) handle.markRetired();
      return handle;
    }

    private void cancelAll() {
      if (trackedTasks.isEmpty()) return;
      final List<TrackedTaskHandle> snapshot = new ArrayList<>(trackedTasks);
      for (int i = 0; i < snapshot.size(); i++) snapshot.get(i).cancel();
      trackedTasks.clear();
    }
  }

  private static final class TrackedTaskHandle implements ScheduledTaskHandle {

    private final Set<TrackedTaskHandle> ownerSet;
    private final AtomicBoolean cancelled = new AtomicBoolean();
    private volatile @Nullable ScheduledTaskHandle delegate;

    private TrackedTaskHandle(final Set<TrackedTaskHandle> ownerSet) {
      this.ownerSet = ownerSet;
    }

    private void bind(final ScheduledTaskHandle handle) {
      this.delegate = handle;
      if (cancelled.get()) handle.cancel();
    }

    private void markRetired() {
      cancelled.set(true);
      ownerSet.remove(this);
    }

    @Override
    public void cancel() {
      if (!cancelled.compareAndSet(false, true)) return;
      ownerSet.remove(this);
      final ScheduledTaskHandle handle = delegate;
      if (handle != null) handle.cancel();
    }

    @Override
    public boolean isCancelled() {
      if (cancelled.get()) return true;
      final ScheduledTaskHandle handle = delegate;
      return handle != null && handle.isCancelled();
    }
  }
}
