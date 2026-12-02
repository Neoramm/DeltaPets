package io.github.neoramm.deltapets.core.nbt;

import io.github.neoramm.deltapets.api.storage.SerializedPetData;
import io.github.neoramm.deltapets.core.model.CoreActivePet;
import io.github.neoramm.deltapets.storage.spi.SerializerRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Direct NMS {@code CustomData} and {@code CompoundTag} codec for sparse tradeable pet eggs without Bukkit PDC.
 */
public final class PetEggCodec {

    /**
     * Current binary NBT schema version written inside encoded pet egg payloads.
     */
    public static final int CURRENT_FORMAT_VERSION = 1;

    /**
     * Root sub-tag key storing serialized pet egg identity and active sparse module payloads.
     */
    public static final String ROOT_TAG_KEY = "deltapets_egg";

    private static final String KEY_VERSION = "v";
    private static final String KEY_PET_UUID_MSB = "pet_uuid_msb";
    private static final String KEY_PET_UUID_LSB = "pet_uuid_lsb";
    private static final String KEY_OWNER_UUID_MSB = "owner_uuid_msb";
    private static final String KEY_OWNER_UUID_LSB = "owner_uuid_lsb";
    private static final String KEY_SPECIES = "species";
    private static final String KEY_CUSTOM_NAME = "custom_name";
    private static final String KEY_ACTIVE_SLOT = "active_slot";
    private static final String KEY_ACTIVE_SKIN = "active_skin";
    private static final String KEY_PACKAGED = "packaged";
    private static final String KEY_MODULES = "modules";

    private PetEggCodec() {
    }

    /**
     * Encodes a live active pet into a {@link CompoundTag} omitting defaults and inactive module states.
     */
    public static @NotNull CompoundTag encodeToTag(
            final @NotNull CoreActivePet pet,
            final @NotNull SerializerRegistry activeSerializers
    ) {
        Objects.requireNonNull(pet, "pet");
        Objects.requireNonNull(activeSerializers, "activeSerializers");
        final CompoundTag root = new CompoundTag();
        writeToTag(root, pet.toSerializedData(activeSerializers), activeSerializers);
        return root;
    }

    /**
     * Writes serialized pet egg metadata into {@code customDataRoot} under {@link #ROOT_TAG_KEY}.
     */
    public static void writeToTag(
            final @NotNull CompoundTag customDataRoot,
            final @NotNull SerializedPetData data,
            final @Nullable SerializerRegistry activeSerializers
    ) {
        Objects.requireNonNull(customDataRoot, "customDataRoot");
        Objects.requireNonNull(data, "data");

        final CompoundTag eggTag = new CompoundTag();
        eggTag.putInt(KEY_VERSION, CURRENT_FORMAT_VERSION);
        eggTag.putLong(KEY_PET_UUID_MSB, data.petUuid().getMostSignificantBits());
        eggTag.putLong(KEY_PET_UUID_LSB, data.petUuid().getLeastSignificantBits());
        eggTag.putLong(KEY_OWNER_UUID_MSB, data.ownerUuid().getMostSignificantBits());
        eggTag.putLong(KEY_OWNER_UUID_LSB, data.ownerUuid().getLeastSignificantBits());
        eggTag.putString(KEY_SPECIES, data.speciesId());
        if (data.customName() != null) eggTag.putString(KEY_CUSTOM_NAME, data.customName());
        if (data.activeSlot() >= 0) eggTag.putInt(KEY_ACTIVE_SLOT, data.activeSlot());
        if (data.activeSkin() != null) eggTag.putString(KEY_ACTIVE_SKIN, data.activeSkin());
        eggTag.putBoolean(KEY_PACKAGED, data.packagedAsEgg());

        if (!data.modulePayloads().isEmpty()) {
            CompoundTag modulesTag = null;
            for (final Map.Entry<String, byte[]> entry : data.modulePayloads().entrySet()) {
                final String compositeKey = entry.getKey();
                final byte[] payload = entry.getValue();
                if (payload == null || payload.length == 0) continue;
                if (activeSerializers != null && !activeSerializers.contains(compositeKey)) continue;
                if (modulesTag == null) modulesTag = new CompoundTag();
                modulesTag.putByteArray(compositeKey, payload);
            }
            if (modulesTag != null) eggTag.put(KEY_MODULES, modulesTag);
        }
        customDataRoot.put(ROOT_TAG_KEY, eggTag);
    }

    /**
     * Decodes serialized pet egg data from {@code customDataRoot}, filtering payloads against {@code activeModules}.
     */
    public static @Nullable SerializedPetData readFromTag(
            final @NotNull CompoundTag customDataRoot,
            final @Nullable Set<String> activeModules
    ) {
        Objects.requireNonNull(customDataRoot, "customDataRoot");
        final CompoundTag eggTag = customDataRoot.getCompound(ROOT_TAG_KEY).orElse(null);
        if (eggTag == null || eggTag.isEmpty()) return null;

        final int version = eggTag.getIntOr(KEY_VERSION, -1);
        if (version != CURRENT_FORMAT_VERSION) {
            throw new IllegalArgumentException("Unsupported pet egg NBT format version: " + version);
        }

        final long petMsb = requireLong(eggTag, KEY_PET_UUID_MSB);
        final long petLsb = requireLong(eggTag, KEY_PET_UUID_LSB);
        final long ownerMsb = requireLong(eggTag, KEY_OWNER_UUID_MSB);
        final long ownerLsb = requireLong(eggTag, KEY_OWNER_UUID_LSB);
        final String speciesId = eggTag.getString(KEY_SPECIES).orElse(null);
        if (speciesId == null || speciesId.isBlank()) {
            throw new IllegalArgumentException("Pet egg NBT tag is missing required species id");
        }

        final String customName = eggTag.getString(KEY_CUSTOM_NAME).orElse(null);
        final int activeSlot = eggTag.getIntOr(KEY_ACTIVE_SLOT, -1);
        final String activeSkin = eggTag.getString(KEY_ACTIVE_SKIN).orElse(null);
        final boolean packaged = eggTag.getBooleanOr(KEY_PACKAGED, true);
        final Map<String, byte[]> payloads = readModulePayloads(eggTag, activeModules);

        return new SerializedPetData(
                new UUID(petMsb, petLsb),
                new UUID(ownerMsb, ownerLsb),
                speciesId,
                customName,
                activeSlot,
                activeSkin,
                packaged,
                payloads
        );
    }

    /**
     * Encodes serialized pet data directly into an immutable NMS {@link CustomData} component.
     */
    public static @NotNull CustomData encodeToCustomData(
            final @NotNull SerializedPetData data,
            final @Nullable SerializerRegistry activeSerializers
    ) {
        final CompoundTag root = new CompoundTag();
        writeToTag(root, data, activeSerializers);
        return CustomData.of(root);
    }

    /**
     * Decodes pet data from a snapshot tag copy of an NMS {@link CustomData} component.
     */
    public static @Nullable SerializedPetData decodeFromCustomData(
            final @NotNull CustomData customData,
            final @Nullable Set<String> activeModules
    ) {
        Objects.requireNonNull(customData, "customData");
        if (customData.isEmpty()) return null;
        return readFromTag(customData.copyTag(), activeModules);
    }

    /**
     * Checks whether {@code customDataRoot} contains an encoded pet egg payload.
     */
    public static boolean hasPetEgg(final @NotNull CompoundTag customDataRoot) {
        Objects.requireNonNull(customDataRoot, "customDataRoot");
        return customDataRoot.contains(ROOT_TAG_KEY);
    }

    /**
     * Checks whether {@code customData} contains an encoded pet egg payload without copying its tag.
     */
    public static boolean hasPetEgg(final @NotNull CustomData customData) {
        Objects.requireNonNull(customData, "customData");
        return !customData.isEmpty() && customData.contains(ROOT_TAG_KEY);
    }

    /**
     * Writes serialized pet data onto a Bukkit {@link ItemStack} via NMS {@code DataComponents.CUSTOM_DATA}.
     */
    public static @NotNull ItemStack writeToBukkitItem(
            final @NotNull ItemStack item,
            final @NotNull SerializedPetData data,
            final @Nullable SerializerRegistry activeSerializers
    ) {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(data, "data");
        return NmsEggItemBridge.writeToBukkitItem(item, data, activeSerializers);
    }

    /**
     * Reads serialized pet data from a Bukkit {@link ItemStack} via NMS {@code DataComponents.CUSTOM_DATA}.
     */
    public static @Nullable SerializedPetData readFromBukkitItem(
            final @Nullable ItemStack item,
            final @Nullable Set<String> activeModules
    ) {
        if (item == null || item.getType().isAir()) return null;
        return NmsEggItemBridge.readFromBukkitItem(item, activeModules);
    }

    private static Map<String, byte[]> readModulePayloads(
            final CompoundTag eggTag,
            final @Nullable Set<String> activeModules
    ) {
        final CompoundTag modulesTag = eggTag.getCompound(KEY_MODULES).orElse(null);
        if (modulesTag == null || modulesTag.isEmpty()) return Map.of();
        Map<String, byte[]> payloads = null;
        for (final String compositeKey : modulesTag.keySet()) {
            if (activeModules != null) {
                final String ownerModule = SerializerRegistry.moduleIdOf(compositeKey);
                if (ownerModule == null || !activeModules.contains(ownerModule)) continue;
            }
            final byte[] bytes = modulesTag.getByteArray(compositeKey).orElse(null);
            if (bytes == null || bytes.length == 0) continue;
            if (payloads == null) payloads = new LinkedHashMap<>(4);
            payloads.put(compositeKey, bytes);
        }
        return payloads == null ? Map.of() : Collections.unmodifiableMap(payloads);
    }

    private static long requireLong(final CompoundTag tag, final String key) {
        return tag.getLong(key).orElseThrow(
                () -> new IllegalArgumentException("Pet egg NBT tag is missing required field '" + key + "'")
        );
    }
}
