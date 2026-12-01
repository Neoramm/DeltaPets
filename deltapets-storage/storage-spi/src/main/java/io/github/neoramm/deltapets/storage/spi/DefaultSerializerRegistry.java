package io.github.neoramm.deltapets.storage.spi;

import io.github.neoramm.deltapets.api.extension.ExtensionHolder;
import io.github.neoramm.deltapets.api.extension.ExtensionKey;
import io.github.neoramm.deltapets.api.storage.ModuleDataSerializer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;
import org.jetbrains.annotations.UnmodifiableView;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

final class DefaultSerializerRegistry implements SerializerRegistry {

    private static final RegisteredEntry[] EMPTY_SNAPSHOT = new RegisteredEntry[0];

    private final Object writeLock = new Object();
    private final Map<String, RegisteredEntry> ordered = new LinkedHashMap<>();
    private final ConcurrentHashMap<String, ModuleDataSerializer<?>> byCompositeKey = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<ExtensionKey<?>, ModuleDataSerializer<?>> byExtensionKey =
            new ConcurrentHashMap<>();
    private volatile RegisteredEntry[] snapshot = EMPTY_SNAPSHOT;
    private volatile List<ModuleDataSerializer<?>> unmodifiableView = List.of();

    @Override
    public void register(final @NotNull ModuleDataSerializer<?> serializer) {
        Objects.requireNonNull(serializer, "serializer");
        final ExtensionKey<?> key = Objects.requireNonNull(serializer.key(), "serializer.key");
        final String composite = SerializerRegistry.compositeKey(key);
        synchronized (writeLock) {
            if (ordered.containsKey(composite)) {
                throw new IllegalStateException("Serializer already registered for key: " + composite);
            }
            ordered.put(composite, new RegisteredEntry(composite, serializer));
            byCompositeKey.put(composite, serializer);
            byExtensionKey.put(key, serializer);
            refreshSnapshotLocked();
        }
    }

    @Override
    public boolean unregister(final @NotNull ExtensionKey<?> key) {
        Objects.requireNonNull(key, "key");
        final String composite = SerializerRegistry.compositeKey(key);
        synchronized (writeLock) {
            final RegisteredEntry existing = ordered.get(composite);
            if (existing == null || !existing.serializer().key().equals(key)) return false;
            ordered.remove(composite);
            byCompositeKey.remove(composite);
            byExtensionKey.remove(key);
            refreshSnapshotLocked();
            return true;
        }
    }

    @Override
    public void unregisterModule(final @NotNull String moduleId) {
        Objects.requireNonNull(moduleId, "moduleId");
        if (moduleId.isBlank()) throw new IllegalArgumentException("moduleId must not be blank");
        synchronized (writeLock) {
            if (ordered.isEmpty()) return;
            boolean changed = false;
            final Iterator<Map.Entry<String, RegisteredEntry>> iterator = ordered.entrySet().iterator();
            while (iterator.hasNext()) {
                final Map.Entry<String, RegisteredEntry> entry = iterator.next();
                final ExtensionKey<?> key = entry.getValue().serializer().key();
                if (!key.moduleId().equals(moduleId)) continue;
                iterator.remove();
                byCompositeKey.remove(entry.getKey());
                byExtensionKey.remove(key);
                changed = true;
            }
            if (changed) refreshSnapshotLocked();
        }
    }

    @Override
    public @Nullable ModuleDataSerializer<?> find(final @NotNull String compositeKey) {
        Objects.requireNonNull(compositeKey, "compositeKey");
        return byCompositeKey.get(compositeKey);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> @Nullable ModuleDataSerializer<T> find(final @NotNull ExtensionKey<T> key) {
        Objects.requireNonNull(key, "key");
        return (ModuleDataSerializer<T>) byExtensionKey.get(key);
    }

    @Override
    public boolean contains(final @NotNull String compositeKey) {
        Objects.requireNonNull(compositeKey, "compositeKey");
        return byCompositeKey.containsKey(compositeKey);
    }

    @Override
    public int size() {
        return byCompositeKey.size();
    }

    @Override
    public boolean isEmpty() {
        return byCompositeKey.isEmpty();
    }

    @Override
    public @NotNull @UnmodifiableView Collection<ModuleDataSerializer<?>> serializers() {
        return unmodifiableView;
    }

    @Override
    public @NotNull @Unmodifiable Map<String, byte[]> serializeExtensions(final @NotNull ExtensionHolder holder) {
        Objects.requireNonNull(holder, "holder");
        final RegisteredEntry[] current = snapshot;
        if (current.length == 0) return Map.of();
        Map<String, byte[]> out = null;
        for (int i = 0; i < current.length; i++) {
            final RegisteredEntry entry = current[i];
            final byte[] encoded = SerializerCodecHelper.encodeIfNonDefault(entry.serializer(), holder);
            if (encoded == null) continue;
            if (out == null) out = new HashMap<>(Math.min(current.length, 8));
            out.put(entry.compositeKey(), encoded);
        }
        return out == null ? Map.of() : Collections.unmodifiableMap(out);
    }

    private void refreshSnapshotLocked() {
        if (ordered.isEmpty()) {
            snapshot = EMPTY_SNAPSHOT;
            unmodifiableView = List.of();
            return;
        }
        final RegisteredEntry[] entries = ordered.values().toArray(EMPTY_SNAPSHOT);
        final ModuleDataSerializer<?>[] serializers = new ModuleDataSerializer<?>[entries.length];
        for (int i = 0; i < entries.length; i++) serializers[i] = entries[i].serializer();
        snapshot = entries;
        unmodifiableView = List.of(serializers);
    }

    private record RegisteredEntry(String compositeKey, ModuleDataSerializer<?> serializer) {
    }
}
