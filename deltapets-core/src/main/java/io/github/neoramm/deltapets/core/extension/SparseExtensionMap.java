package io.github.neoramm.deltapets.core.extension;

import io.github.neoramm.deltapets.api.extension.ExtensionHolder;
import io.github.neoramm.deltapets.api.extension.ExtensionKey;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lazy sparse extension container that allocates no backing map until a non-null module extension is stored.
 */
public final class SparseExtensionMap implements ExtensionHolder {

    private final Object lock = new Object();
    private volatile @Nullable ConcurrentHashMap<ExtensionKey<?>, Object> entries;

    /**
     * Creates an empty sparse extension map with zero allocated internal storage.
     */
    public SparseExtensionMap() {
    }

    @Override
    public <T> @Nullable T extension(final @NotNull ExtensionKey<T> key) {
        Objects.requireNonNull(key, "key");
        final ConcurrentHashMap<ExtensionKey<?>, Object> map = entries;
        if (map == null) return null;
        final Object value = map.get(key);
        return value == null ? null : key.type().cast(value);
    }

    @Override
    public <T> @Nullable T setExtension(final @NotNull ExtensionKey<T> key, final @Nullable T value) {
        Objects.requireNonNull(key, "key");
        if (value == null) {
            if (entries == null) return null;
            synchronized (lock) {
                final ConcurrentHashMap<ExtensionKey<?>, Object> map = entries;
                if (map == null) return null;
                final Object previous = map.remove(key);
                if (map.isEmpty()) entries = null;
                return previous == null ? null : key.type().cast(previous);
            }
        }
        if (!key.type().isInstance(value)) {
            throw new IllegalArgumentException(
                    "Extension value of type " + value.getClass().getName()
                            + " is incompatible with " + key.type().getName()
            );
        }
        synchronized (lock) {
            ConcurrentHashMap<ExtensionKey<?>, Object> map = entries;
            if (map == null) {
                map = new ConcurrentHashMap<>(4);
                entries = map;
            }
            final Object previous = map.put(key, value);
            return previous == null ? null : key.type().cast(previous);
        }
    }

    @Override
    public boolean hasExtension(final @NotNull ExtensionKey<?> key) {
        Objects.requireNonNull(key, "key");
        final ConcurrentHashMap<ExtensionKey<?>, Object> map = entries;
        return map != null && map.containsKey(key);
    }

    @Override
    public void clearModuleExtensions(final @NotNull String moduleId) {
        Objects.requireNonNull(moduleId, "moduleId");
        if (moduleId.isBlank()) throw new IllegalArgumentException("moduleId must not be blank");
        if (entries == null) return;
        synchronized (lock) {
            final ConcurrentHashMap<ExtensionKey<?>, Object> map = entries;
            if (map == null) return;
            final Iterator<ExtensionKey<?>> iterator = map.keySet().iterator();
            while (iterator.hasNext()) {
                if (iterator.next().moduleId().equals(moduleId)) iterator.remove();
            }
            if (map.isEmpty()) entries = null;
        }
    }

    /**
     * Removes all attached extensions and releases internal storage references immediately.
     */
    public void clear() {
        if (entries == null) return;
        synchronized (lock) {
            final ConcurrentHashMap<ExtensionKey<?>, Object> map = entries;
            if (map == null) return;
            map.clear();
            entries = null;
        }
    }

    /**
     * Returns the number of non-null extension values currently stored.
     */
    public int size() {
        final ConcurrentHashMap<ExtensionKey<?>, Object> map = entries;
        return map == null ? 0 : map.size();
    }

    /**
     * Checks whether this container holds zero attached extensions.
     */
    public boolean isEmpty() {
        return size() == 0;
    }

    /**
     * Indicates whether the internal backing map is currently allocated in memory.
     */
    public boolean isStorageAllocated() {
        return entries != null;
    }
}
