package io.github.neoramm.deltapets.core.nbt;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import org.jetbrains.annotations.NotNull;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Objects;

/**
 * Compact binary serialization helper for NMS {@link CompoundTag} payloads without Bukkit serialization overhead.
 */
public final class NbtBinaryCodec {

    /**
     * Default maximum decompressed NBT byte quota enforced when decoding binary payloads.
     */
    public static final long DEFAULT_MAX_BYTES = 1_048_576L;

    private NbtBinaryCodec() {
    }

    /**
     * Encodes an NMS {@link CompoundTag} directly into an uncompressed binary byte array.
     */
    public static byte[] toBytes(final @NotNull CompoundTag tag) {
        Objects.requireNonNull(tag, "tag");
        try (
                final ByteArrayOutputStream baos = new ByteArrayOutputStream(128);
                final DataOutputStream out = new DataOutputStream(baos)
        ) {
            NbtIo.write(tag, out);
            out.flush();
            return baos.toByteArray();
        } catch (final IOException e) {
            throw new IllegalStateException("Failed to serialize CompoundTag to bytes", e);
        }
    }

    /**
     * Decodes an uncompressed binary payload into an NMS {@link CompoundTag} under {@link #DEFAULT_MAX_BYTES}.
     */
    public static @NotNull CompoundTag fromBytes(final byte[] bytes) {
        return fromBytes(bytes, DEFAULT_MAX_BYTES);
    }

    /**
     * Decodes an uncompressed binary payload into an NMS {@link CompoundTag} enforcing {@code maxBytes}.
     */
    public static @NotNull CompoundTag fromBytes(final byte[] bytes, final long maxBytes) {
        Objects.requireNonNull(bytes, "bytes");
        if (maxBytes <= 0L) throw new IllegalArgumentException("maxBytes must be > 0");
        if (bytes.length == 0) throw new IllegalArgumentException("NBT payload must not be empty");
        try (
                final ByteArrayInputStream bais = new ByteArrayInputStream(bytes);
                final DataInputStream in = new DataInputStream(bais)
        ) {
            return NbtIo.read(in, NbtAccounter.create(maxBytes));
        } catch (final RuntimeException | IOException e) {
            throw new IllegalArgumentException("Failed to deserialize CompoundTag payload", e);
        }
    }

    /**
     * Encodes an NMS {@link CompoundTag} into a GZIP-compressed binary byte array for async persistence.
     */
    public static byte[] toCompressedBytes(final @NotNull CompoundTag tag) {
        Objects.requireNonNull(tag, "tag");
        try (final ByteArrayOutputStream baos = new ByteArrayOutputStream(128)) {
            NbtIo.writeCompressed(tag, baos);
            return baos.toByteArray();
        } catch (final IOException e) {
            throw new IllegalStateException("Failed to compress CompoundTag to bytes", e);
        }
    }

    /**
     * Decodes a GZIP-compressed binary payload into an NMS {@link CompoundTag} under {@link #DEFAULT_MAX_BYTES}.
     */
    public static @NotNull CompoundTag fromCompressedBytes(final byte[] bytes) {
        return fromCompressedBytes(bytes, DEFAULT_MAX_BYTES);
    }

    /**
     * Decodes a GZIP-compressed binary payload into an NMS {@link CompoundTag} enforcing {@code maxBytes}.
     */
    public static @NotNull CompoundTag fromCompressedBytes(final byte[] bytes, final long maxBytes) {
        Objects.requireNonNull(bytes, "bytes");
        if (maxBytes <= 0L) throw new IllegalArgumentException("maxBytes must be > 0");
        if (bytes.length == 0) throw new IllegalArgumentException("Compressed NBT payload must not be empty");
        try (final ByteArrayInputStream bais = new ByteArrayInputStream(bytes)) {
            return NbtIo.readCompressed(bais, NbtAccounter.create(maxBytes));
        } catch (final RuntimeException | IOException e) {
            throw new IllegalArgumentException("Failed to decompress CompoundTag payload", e);
        }
    }
}
