package io.github.neoramm.deltapets.storage.spi;

import io.github.neoramm.deltapets.api.extension.ExtensionHolder;
import io.github.neoramm.deltapets.api.storage.ModuleDataSerializer;

import java.util.Objects;

final class SerializerCodecHelper {

    private SerializerCodecHelper() {
    }

    static <T> byte[] encodeIfNonDefault(
            final ModuleDataSerializer<T> serializer,
            final ExtensionHolder holder
    ) {
        final T value = holder.extension(serializer.key());
        if (value == null || serializer.isDefault(value)) return null;
        return Objects.requireNonNull(
                serializer.serialize(value),
                "serializer.serialize must not return null"
        );
    }

    static <T> void decodeInto(
            final ModuleDataSerializer<T> serializer,
            final byte[] payload,
            final ExtensionHolder target
    ) {
        final T decoded = Objects.requireNonNull(
                serializer.deserialize(payload),
                "serializer.deserialize must not return null"
        );
        target.setExtension(serializer.key(), decoded);
    }
}
