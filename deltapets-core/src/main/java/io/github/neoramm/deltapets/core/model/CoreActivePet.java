package io.github.neoramm.deltapets.core.model;

import io.github.neoramm.deltapets.api.extension.ExtensionKey;
import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.PetArchetype;
import io.github.neoramm.deltapets.api.model.PetMovementMode;
import io.github.neoramm.deltapets.api.model.PetSnapshot;
import io.github.neoramm.deltapets.api.model.PetSpecies;
import io.github.neoramm.deltapets.api.model.PhysicsDefinition;
import io.github.neoramm.deltapets.api.storage.SerializedPetData;
import io.github.neoramm.deltapets.core.extension.SparseExtensionMap;
import io.github.neoramm.deltapets.storage.spi.SerializerRegistry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Live active pet state backed by compact bitmask flags and lazy sparse module extensions.
 */
public final class CoreActivePet implements ActivePet {

    private static final VarHandle FLAGS = resolveFlagsHandle();
    private static final int FLAG_MOUNTED = 1;
    private static final int FLAG_SITTING = 1 << 1;
    private static final int FLAG_ROAMING = 1 << 2;
    private static final int FLAG_HIDDEN = 1 << 3;
    private static final int FLAG_FLIPPED = 1 << 4;
    private static final int FLAG_SILENT = 1 << 5;
    private static final int FLAG_GLOWING = 1 << 6;

    private final UUID uuid;
    private final UUID ownerUuid;
    private final PetSpecies species;
    private final SparseExtensionMap extensions = new SparseExtensionMap();
    private final @Nullable SerializerRegistry serializerRegistry;

    private volatile PetArchetype archetype;
    private volatile @Nullable String customName;
    private volatile @Nullable String activeSkin;
    private volatile int activeSlot;
    private volatile PetMovementMode movementMode;
    private volatile int flags;
    private volatile boolean packagedAsEgg;

    /**
     * Creates a live active pet initialized from its species defaults and optional serializer registry.
     */
    public CoreActivePet(
            final @NotNull UUID uuid,
            final @NotNull UUID ownerUuid,
            final @NotNull PetSpecies species,
            final int activeSlot,
            final @Nullable SerializerRegistry serializerRegistry
    ) {
        this.uuid = Objects.requireNonNull(uuid, "uuid");
        this.ownerUuid = Objects.requireNonNull(ownerUuid, "ownerUuid");
        this.species = Objects.requireNonNull(species, "species");
        if (activeSlot < -1) throw new IllegalArgumentException("activeSlot must be >= -1");
        this.activeSlot = activeSlot;
        this.serializerRegistry = serializerRegistry;
        this.archetype = species.defaultArchetype();
        final PhysicsDefinition physics = species.render().physics();
        this.movementMode = physics.defaultMovementMode();
        int initialFlags = 0;
        if (physics.silent()) initialFlags |= FLAG_SILENT;
        if (physics.glow()) initialFlags |= FLAG_GLOWING;
        this.flags = initialFlags;
    }

    /**
     * Reconstructs a live pet instance from persisted sparse storage data and deserializes active extensions.
     */
    public static @NotNull CoreActivePet fromSerialized(
            final @NotNull SerializedPetData data,
            final @NotNull PetSpecies species,
            final @Nullable SerializerRegistry serializers
    ) {
        Objects.requireNonNull(data, "data");
        Objects.requireNonNull(species, "species");
        if (!data.speciesId().equals(species.id())) {
            throw new IllegalArgumentException(
                    "Species mismatch: expected '" + data.speciesId() + "' but got '" + species.id() + "'"
            );
        }
        final CoreActivePet pet = new CoreActivePet(
                data.petUuid(),
                data.ownerUuid(),
                species,
                data.activeSlot(),
                serializers
        );
        pet.rename(data.customName());
        pet.activeSkin(data.activeSkin());
        pet.packagedAsEgg(data.packagedAsEgg());
        if (serializers != null && !data.modulePayloads().isEmpty()) {
            serializers.deserializeExtensions(data.modulePayloads(), pet);
        }
        return pet;
    }

    /**
     * Reconstructs a live pet instance from a snapshot and deserializes active module extensions.
     */
    public static @NotNull CoreActivePet fromSnapshot(
            final @NotNull PetSnapshot snapshot,
            final @NotNull PetSpecies species,
            final @Nullable SerializerRegistry serializers
    ) {
        Objects.requireNonNull(snapshot, "snapshot");
        final SerializedPetData data = new SerializedPetData(
                snapshot.uuid(),
                snapshot.ownerUuid(),
                snapshot.speciesId(),
                snapshot.customName(),
                snapshot.activeSlot(),
                snapshot.activeSkin(),
                snapshot.packagedAsEgg(),
                snapshot.modulePayloads()
        );
        return fromSerialized(data, species, serializers);
    }

    @Override
    public @NotNull UUID uuid() {
        return uuid;
    }

    @Override
    public @NotNull UUID ownerUuid() {
        return ownerUuid;
    }

    @Override
    public @NotNull PetSpecies species() {
        return species;
    }

    @Override
    public @NotNull PetArchetype archetype() {
        return archetype;
    }

    /**
     * Overrides the active behavioral archetype, typically for world-level rule enforcement.
     */
    public void archetype(final @NotNull PetArchetype archetype) {
        this.archetype = Objects.requireNonNull(archetype, "archetype");
    }

    @Override
    public @Nullable String customName() {
        return customName;
    }

    @Override
    public void rename(final @Nullable String customName) {
        this.customName = customName == null || customName.isBlank() ? null : customName;
    }

    @Override
    public @NotNull String displayName() {
        final String name = customName;
        return name != null ? name : species.displayName();
    }

    @Override
    public @Nullable String activeSkin() {
        return activeSkin;
    }

    @Override
    public void activeSkin(final @Nullable String skinId) {
        this.activeSkin = skinId == null || skinId.isBlank() ? null : skinId;
    }

    @Override
    public int activeSlot() {
        return activeSlot;
    }

    /**
     * Updates the summon slot index occupied by this pet, or {@code -1} when unsummoned.
     */
    public void activeSlot(final int activeSlot) {
        if (activeSlot < -1) throw new IllegalArgumentException("activeSlot must be >= -1");
        this.activeSlot = activeSlot;
    }

    @Override
    public @NotNull PetMovementMode movementMode() {
        return movementMode;
    }

    @Override
    public void movementMode(final @NotNull PetMovementMode mode) {
        this.movementMode = Objects.requireNonNull(mode, "mode");
    }

    @Override
    public boolean isMounted() {
        return hasFlag(FLAG_MOUNTED);
    }

    /**
     * Sets whether the owner or another rider is currently mounted on this pet.
     */
    public void mounted(final boolean mounted) {
        setFlag(FLAG_MOUNTED, mounted);
    }

    @Override
    public boolean isSitting() {
        return hasFlag(FLAG_SITTING);
    }

    @Override
    public void sitting(final boolean sitting) {
        setFlag(FLAG_SITTING, sitting);
    }

    @Override
    public boolean isRoaming() {
        return hasFlag(FLAG_ROAMING);
    }

    /**
     * Sets whether this pet is autonomously roaming around an anchor point.
     */
    public void roaming(final boolean roaming) {
        setFlag(FLAG_ROAMING, roaming);
    }

    @Override
    public boolean isHidden() {
        return hasFlag(FLAG_HIDDEN);
    }

    /**
     * Sets whether world rendering is suppressed for this pet.
     */
    public void hidden(final boolean hidden) {
        setFlag(FLAG_HIDDEN, hidden);
    }

    @Override
    public boolean isFlipped() {
        return hasFlag(FLAG_FLIPPED);
    }

    @Override
    public void flipped(final boolean flipped) {
        setFlag(FLAG_FLIPPED, flipped);
    }

    @Override
    public boolean isSilent() {
        return hasFlag(FLAG_SILENT);
    }

    /**
     * Sets whether ambient entity sounds are muted for this pet.
     */
    public void silent(final boolean silent) {
        setFlag(FLAG_SILENT, silent);
    }

    @Override
    public boolean isGlowing() {
        return hasFlag(FLAG_GLOWING);
    }

    /**
     * Sets whether the glowing outline visual effect is active on this pet.
     */
    public void glowing(final boolean glowing) {
        setFlag(FLAG_GLOWING, glowing);
    }

    /**
     * Indicates whether this pet instance is currently packaged inside a tradeable egg item.
     */
    public boolean isPackagedAsEgg() {
        return packagedAsEgg;
    }

    /**
     * Marks whether this pet instance is currently stored inside a packaged egg item.
     */
    public void packagedAsEgg(final boolean packagedAsEgg) {
        this.packagedAsEgg = packagedAsEgg;
    }

    @Override
    public <T> @Nullable T extension(final @NotNull ExtensionKey<T> key) {
        return extensions.extension(key);
    }

    @Override
    public <T> @Nullable T setExtension(final @NotNull ExtensionKey<T> key, final @Nullable T value) {
        return extensions.setExtension(key, value);
    }

    @Override
    public boolean hasExtension(final @NotNull ExtensionKey<?> key) {
        return extensions.hasExtension(key);
    }

    @Override
    public void clearModuleExtensions(final @NotNull String moduleId) {
        extensions.clearModuleExtensions(moduleId);
    }

    @Override
    public @NotNull PetSnapshot snapshot() {
        return snapshot(serializerRegistry);
    }

    /**
     * Captures a persistent snapshot encoding non-default active module payloads via {@code serializers}.
     */
    public @NotNull PetSnapshot snapshot(final @Nullable SerializerRegistry serializers) {
        final Map<String, byte[]> payloads = encodeSparsePayloads(serializers);
        return new PetSnapshot(
                uuid,
                ownerUuid,
                species.id(),
                customName,
                activeSlot,
                activeSkin,
                packagedAsEgg,
                payloads
        );
    }

    /**
     * Exports this pet as a sparse {@link SerializedPetData} record omitting default and inactive module states.
     */
    public @NotNull SerializedPetData toSerializedData(final @Nullable SerializerRegistry serializers) {
        final Map<String, byte[]> payloads = encodeSparsePayloads(serializers);
        return new SerializedPetData(
                uuid,
                ownerUuid,
                species.id(),
                customName,
                activeSlot,
                activeSkin,
                packagedAsEgg,
                payloads
        );
    }

    /**
     * Indicates whether this pet currently allocates internal storage for module extensions.
     */
    public boolean hasAllocatedExtensions() {
        return extensions.isStorageAllocated();
    }

    private Map<String, byte[]> encodeSparsePayloads(final @Nullable SerializerRegistry serializers) {
        if (serializers == null || extensions.isEmpty()) return Map.of();
        return serializers.serializeExtensions(this);
    }

    private boolean hasFlag(final int mask) {
        return (flags & mask) != 0;
    }

    private void setFlag(final int mask, final boolean enabled) {
        if (enabled) FLAGS.getAndBitwiseOr(this, mask);
        else FLAGS.getAndBitwiseAnd(this, ~mask);
    }

    private static VarHandle resolveFlagsHandle() {
        try {
            return MethodHandles.lookup().findVarHandle(CoreActivePet.class, "flags", int.class);
        } catch (final ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }
}
