package io.github.neoramm.deltapets.core.module;

import io.github.neoramm.deltapets.api.DeltaPetsAPI;
import io.github.neoramm.deltapets.api.module.ModuleContext;
import io.github.neoramm.deltapets.api.scheduler.ScheduledTaskHandle;
import io.github.neoramm.deltapets.api.scheduler.SchedulerAdapter;
import io.github.neoramm.deltapets.api.storage.ModuleDataSerializer;
import io.github.neoramm.deltapets.api.tick.PetTickStage;
import io.github.neoramm.deltapets.api.trigger.PetKeys;
import io.github.neoramm.deltapets.api.trigger.PetTriggerTypes;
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
import java.util.function.Function;
import java.util.function.Predicate;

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
    private final @Nullable TriggerEngine triggerEngine;
    private final @Nullable PetKeys petKeys;
    private final @Nullable PetTriggerTypes petTriggerTypes;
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
        this.moduleId = Objects.requireNonNull(moduleId, "moduleId");
        if (moduleId.isBlank()) throw new IllegalArgumentException("moduleId must not be blank");
        this.api = Objects.requireNonNull(api, "api");
        this.dataDirectory = Objects.requireNonNull(dataDirectory, "dataDirectory");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.scopedScheduler = new ScopedSchedulerAdapter(Objects.requireNonNull(scheduler, "scheduler"));
        this.moduleEnabledCheck = Objects.requireNonNull(moduleEnabledCheck, "moduleEnabledCheck");
        this.serviceRegistry = Objects.requireNonNull(serviceRegistry, "serviceRegistry");
        this.tickStageSink = Objects.requireNonNull(tickStageSink, "tickStageSink");
        this.serializerRegistry = Objects.requireNonNull(serializerRegistry, "serializerRegistry");
        this.triggerEngine = triggerEngine;
        this.petKeys = petKeys;
        this.petTriggerTypes = petTriggerTypes;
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
        return triggerEngine;
    }

    @Override
    public @Nullable PetKeys petKeys() {
        return petKeys;
    }

    @Override
    public @Nullable PetTriggerTypes petTriggerTypes() {
        return petTriggerTypes;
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
     * Releases all services, tick stages, serializers, and scheduled tasks owned by this module.
     */
    public void cleanup() {
        active = false;
        scopedScheduler.cancelAll();
        tickStageSink.unregisterModule(moduleId);
        serializerRegistry.unregisterModule(moduleId);
        serviceRegistry.unregisterModule(moduleId);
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
        public @NotNull ScheduledTaskHandle runGlobal(final @NotNull Runnable task) {
            Objects.requireNonNull(task, "task");
            return trackOneShot(task, wrapped -> delegate.runGlobal(wrapped));
        }

        @Override
        public @NotNull ScheduledTaskHandle runGlobalLater(final @NotNull Runnable task, final long delayTicks) {
            Objects.requireNonNull(task, "task");
            return trackOneShot(task, wrapped -> delegate.runGlobalLater(wrapped, delayTicks));
        }

        @Override
        public @NotNull ScheduledTaskHandle runGlobalTimer(
                final @NotNull Runnable task,
                final long delayTicks,
                final long periodTicks
        ) {
            Objects.requireNonNull(task, "task");
            return trackRepeating(task, wrapped -> delegate.runGlobalTimer(wrapped, delayTicks, periodTicks));
        }

        @Override
        public @NotNull ScheduledTaskHandle runAsync(final @NotNull Runnable task) {
            Objects.requireNonNull(task, "task");
            return trackOneShot(task, wrapped -> delegate.runAsync(wrapped));
        }

        @Override
        public @NotNull ScheduledTaskHandle runAsyncLater(final @NotNull Runnable task, final long delayMillis) {
            Objects.requireNonNull(task, "task");
            return trackOneShot(task, wrapped -> delegate.runAsyncLater(wrapped, delayMillis));
        }

        @Override
        public @NotNull ScheduledTaskHandle runAsyncTimer(
                final @NotNull Runnable task,
                final long delayMillis,
                final long periodMillis
        ) {
            Objects.requireNonNull(task, "task");
            return trackRepeating(task, wrapped -> delegate.runAsyncTimer(wrapped, delayMillis, periodMillis));
        }

        @Override
        public @NotNull ScheduledTaskHandle runEntity(final @NotNull Entity entity, final @NotNull Runnable task) {
            Objects.requireNonNull(entity, "entity");
            Objects.requireNonNull(task, "task");
            return trackOneShot(task, wrapped -> delegate.runEntity(entity, wrapped));
        }

        @Override
        public @NotNull ScheduledTaskHandle runLocation(
                final @NotNull Location location,
                final @NotNull Runnable task
        ) {
            Objects.requireNonNull(location, "location");
            Objects.requireNonNull(task, "task");
            return trackOneShot(task, wrapped -> delegate.runLocation(location, wrapped));
        }

        @Override
        public boolean isOwnedByCurrentRegion(final @NotNull Location location) {
            return delegate.isOwnedByCurrentRegion(location);
        }

        private ScheduledTaskHandle trackOneShot(
                final Runnable task,
                final Function<Runnable, ScheduledTaskHandle> launcher
        ) {
            requireActive();
            final TrackedTaskHandle handle = new TrackedTaskHandle(trackedTasks);
            trackedTasks.add(handle);
            final ScheduledTaskHandle rawHandle;
            try {
                rawHandle = launcher.apply(() -> {
                    try {
                        if (active && !handle.isCancelled()) task.run();
                    } finally {
                        trackedTasks.remove(handle);
                    }
                });
            } catch (final RuntimeException | Error failure) {
                trackedTasks.remove(handle);
                throw failure;
            }
            handle.bind(rawHandle);
            if (!active) handle.cancel();
            return handle;
        }

        private ScheduledTaskHandle trackRepeating(
                final Runnable task,
                final Function<Runnable, ScheduledTaskHandle> launcher
        ) {
            requireActive();
            final TrackedTaskHandle handle = new TrackedTaskHandle(trackedTasks);
            trackedTasks.add(handle);
            final ScheduledTaskHandle rawHandle;
            try {
                rawHandle = launcher.apply(() -> {
                    if (active && !handle.isCancelled()) task.run();
                });
            } catch (final RuntimeException | Error failure) {
                trackedTasks.remove(handle);
                throw failure;
            }
            handle.bind(rawHandle);
            if (!active) handle.cancel();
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
