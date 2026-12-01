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
import java.util.Map;
import java.util.Objects;

/**
 * Fast-lookup registry mapping active {@code moduleId:key} identifiers to sparse {@link ModuleDataSerializer}s.
 */
public interface SerializerRegistry {

    /**
     * Creates a thread-safe serializer registry optimized for concurrent lookups and sparse serialization.
     */
    static @NotNull SerializerRegistry create() {
        return new DefaultSerializerRegistry();
    }

    /**
     * Builds the canonical {@code moduleId:key} lookup identifier for an extension key.
     */
    static @NotNull String compositeKey(final @NotNull ExtensionKey<?> key) {
        Objects.requireNonNull(key, "key");
        return compositeKey(key.moduleId(), key.key());
    }

    /**
     * Builds the canonical {@code moduleId:key} lookup identifier after validating both segments.
     */
    static @NotNull String compositeKey(final @NotNull String moduleId, final @NotNull String key) {
        Objects.requireNonNull(moduleId, "moduleId");
        Objects.requireNonNull(key, "key");
        if (moduleId.isBlank()) throw new IllegalArgumentException("moduleId must not be blank");
        if (key.isBlank()) throw new IllegalArgumentException("key must not be blank");
        if (moduleId.indexOf(':') >= 0) throw new IllegalArgumentException("moduleId must not contain ':'");
        return moduleId + ":" + key;
    }

    /**
     * Extracts the owning module identifier from a {@code moduleId:key} identifier, or {@code null} if malformed.
     */
    static @Nullable String moduleIdOf(final @NotNull String compositeKey) {
        Objects.requireNonNull(compositeKey, "compositeKey");
        final int separator = compositeKey.indexOf(':');
        if (separator <= 0 || separator >= compositeKey.length() - 1) return null;
        final String moduleId = compositeKey.substring(0, separator);
        return moduleId.isBlank() ? null : moduleId;
    }

    /**
     * Registers a serializer for an enabled module under its canonical {@code moduleId:key} identifier.
     */
    void register(final @NotNull ModuleDataSerializer<?> serializer);

    /**
     * Unregisters the serializer associated with {@code key}, returning {@code true} if removed.
     */
    boolean unregister(final @NotNull ExtensionKey<?> key);

    /**
     * Unregisters every serializer owned by {@code moduleId} when that module is disabled or reloaded.
     */
    void unregisterModule(final @NotNull String moduleId);

    /**
     * Looks up the registered serializer for {@code compositeKey}, or {@code null} if absent.
     */
    @Nullable ModuleDataSerializer<?> find(final @NotNull String compositeKey);

    /**
     * Looks up the registered serializer for {@code moduleId} and {@code key}, or {@code null} if absent.
     */
    default @Nullable ModuleDataSerializer<?> find(final @NotNull String moduleId, final @NotNull String key) {
        return find(compositeKey(moduleId, key));
    }

    /**
     * Looks up the typed serializer registered for {@code key}, or {@code null} if absent or mismatched.
     */
    @SuppressWarnings("unchecked")
    default <T> @Nullable ModuleDataSerializer<T> find(final @NotNull ExtensionKey<T> key) {
        Objects.requireNonNull(key, "key");
        final ModuleDataSerializer<?> serializer = find(compositeKey(key));
        if (serializer == null || !serializer.key().equals(key)) return null;
        return (ModuleDataSerializer<T>) serializer;
    }

    /**
     * Checks whether a serializer is registered under the specified {@code compositeKey}.
     */
    default boolean contains(final @NotNull String compositeKey) {
        return find(compositeKey) != null;
    }

    /**
     * Returns the number of serializers currently registered for enabled modules.
     */
    int size();

    /**
     * Checks whether no serializers are currently registered.
     */
    default boolean isEmpty() {
        return size() == 0;
    }

    /**
     * Returns an unmodifiable view of all serializers registered for active modules.
     */
    @NotNull
    @UnmodifiableView
    Collection<ModuleDataSerializer<?>> serializers();

    /**
     * Serializes non-default extensions present on {@code holder} exclusively for registered active modules.
     */
    default @NotNull @Unmodifiable Map<String, byte[]> serializeExtensions(final @NotNull ExtensionHolder holder) {
        Objects.requireNonNull(holder, "holder");
        final Collection<ModuleDataSerializer<?>> active = serializers();
        if (active.isEmpty()) return Map.of();
        Map<String, byte[]> out = null;
        for (final ModuleDataSerializer<?> serializer : active) {
            final byte[] encoded = SerializerCodecHelper.encodeIfNonDefault(serializer, holder);
            if (encoded == null) continue;
            if (out == null) out = new HashMap<>(4);
            out.put(compositeKey(serializer.key()), encoded);
        }
        return out == null ? Map.of() : Collections.unmodifiableMap(out);
    }

    /**
     * Decodes persisted payloads into {@code target}, ignoring keys from disabled or unregistered modules.
     */
    default void deserializeExtensions(
            final @NotNull Map<String, byte[]> payloads,
            final @NotNull ExtensionHolder target
    ) {
        Objects.requireNonNull(payloads, "payloads");
        Objects.requireNonNull(target, "target");
        if (payloads.isEmpty() || isEmpty()) return;
        for (final Map.Entry<String, byte[]> entry : payloads.entrySet()) {
            final String key = Objects.requireNonNull(entry.getKey(), "payload key");
            final byte[] payload = Objects.requireNonNull(entry.getValue(), "payload bytes");
            final ModuleDataSerializer<?> serializer = find(key);
            if (serializer == null) continue;
            SerializerCodecHelper.decodeInto(serializer, payload, target);
        }
    }
}
