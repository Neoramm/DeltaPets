package io.github.neoramm.deltapets.core.module;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe registry storing inter-module services with explicit module ownership tracking.
 */
public final class ModuleServiceRegistry {

    private final Map<Class<?>, OwnedService<?>> services = new ConcurrentHashMap<>();

    /**
     * Creates an empty modular service registry.
     */
    public ModuleServiceRegistry() {
    }

    /**
     * Registers a service implementation owned by {@code ownerModuleId}, rejecting duplicate types.
     */
    public <T> void register(
            final @NotNull String ownerModuleId,
            final @NotNull Class<T> serviceType,
            final @NotNull T service
    ) {
        Objects.requireNonNull(ownerModuleId, "ownerModuleId");
        Objects.requireNonNull(serviceType, "serviceType");
        Objects.requireNonNull(service, "service");
        if (ownerModuleId.isBlank()) throw new IllegalArgumentException("ownerModuleId must not be blank");
        if (!serviceType.isInstance(service)) {
            throw new IllegalArgumentException(
                    "Service " + service.getClass().getName() + " does not implement " + serviceType.getName()
            );
        }
        final OwnedService<T> entry = new OwnedService<>(ownerModuleId, service);
        final OwnedService<?> existing = services.putIfAbsent(serviceType, entry);
        if (existing != null) {
            throw new IllegalStateException(
                    "Service " + serviceType.getName() + " is already registered by module '"
                            + existing.ownerModuleId() + "'"
            );
        }
    }

    /**
     * Looks up a registered service instance by its contract type, or {@code null} if absent.
     */
    public <T> @Nullable T find(final @NotNull Class<T> serviceType) {
        Objects.requireNonNull(serviceType, "serviceType");
        final OwnedService<?> entry = services.get(serviceType);
        return entry == null ? null : serviceType.cast(entry.instance());
    }

    /**
     * Unregisters every service owned by {@code ownerModuleId} when that module disables or reloads.
     */
    public void unregisterModule(final @NotNull String ownerModuleId) {
        Objects.requireNonNull(ownerModuleId, "ownerModuleId");
        if (ownerModuleId.isBlank() || services.isEmpty()) return;
        final Iterator<Map.Entry<Class<?>, OwnedService<?>>> iterator = services.entrySet().iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getValue().ownerModuleId().equals(ownerModuleId)) iterator.remove();
        }
    }

    /**
     * Returns the number of active services currently registered across all enabled modules.
     */
    public int size() {
        return services.size();
    }

    private record OwnedService<T>(String ownerModuleId, T instance) {
    }
}
