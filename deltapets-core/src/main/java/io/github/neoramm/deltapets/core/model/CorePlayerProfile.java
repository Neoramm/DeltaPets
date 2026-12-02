package io.github.neoramm.deltapets.core.model;

import io.github.neoramm.deltapets.api.extension.ExtensionKey;
import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.PetSnapshot;
import io.github.neoramm.deltapets.api.model.PlayerPetProfile;
import io.github.neoramm.deltapets.api.storage.SerializedPetData;
import io.github.neoramm.deltapets.core.extension.SparseExtensionMap;
import io.github.neoramm.deltapets.storage.spi.PlayerStorageRecord;
import io.github.neoramm.deltapets.storage.spi.SerializerRegistry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnmodifiableView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Player pet profile managing preferences, zero-allocation indexed active slots, owned pets, and sparse extensions.
 */
public final class CorePlayerProfile implements PlayerPetProfile {

    private final Object lock = new Object();
    private final UUID playerUuid;
    private final SparseExtensionMap extensions = new SparseExtensionMap();
    private final List<ActivePet> activePetsBacking = new ArrayList<>();
    private final Map<UUID, PetSnapshot> ownedById = new LinkedHashMap<>();
    private final List<PetSnapshot> ownedBacking = new ArrayList<>();

    private volatile List<ActivePet> activePetsSnapshot = List.of();
    private volatile List<PetSnapshot> ownedSnapshot = List.of();
    private volatile String language;
    private volatile boolean hideOthers;
    private volatile boolean reduceMotion;
    private volatile CoreActivePet[] slotPets;

    /**
     * Creates a player profile with baseline preferences and capacity for {@code maxActiveSlots} pets.
     */
    public CorePlayerProfile(
            final @NotNull UUID playerUuid,
            final @NotNull String language,
            final boolean hideOthers,
            final boolean reduceMotion,
            final int maxActiveSlots
    ) {
        this.playerUuid = Objects.requireNonNull(playerUuid, "playerUuid");
        Objects.requireNonNull(language, "language");
        if (language.isBlank()) throw new IllegalArgumentException("language must not be blank");
        if (maxActiveSlots < 1) throw new IllegalArgumentException("maxActiveSlots must be >= 1");
        this.language = language;
        this.hideOthers = hideOthers;
        this.reduceMotion = reduceMotion;
        this.slotPets = new CoreActivePet[maxActiveSlots];
    }

    /**
     * Reconstructs a live player profile from persisted storage data, ignoring inactive module payloads.
     */
    public static @NotNull CorePlayerProfile fromStorageRecord(
            final @NotNull PlayerStorageRecord record,
            final int maxActiveSlots,
            final @Nullable SerializerRegistry serializers
    ) {
        Objects.requireNonNull(record, "record");
        final CorePlayerProfile profile = new CorePlayerProfile(
                record.playerUuid(),
                record.language(),
                record.hideOthers(),
                record.reduceMotion(),
                maxActiveSlots
        );
        if (serializers != null && !record.modulePayloads().isEmpty()) {
            serializers.deserializeExtensions(record.modulePayloads(), profile);
        }
        final List<SerializedPetData> pets = record.pets();
        for (int i = 0; i < pets.size(); i++) {
            final SerializedPetData pet = pets.get(i);
            final Map<String, byte[]> filteredPayloads = filterActivePayloads(pet.modulePayloads(), serializers);
            profile.putOwnedPet(new PetSnapshot(
                    pet.petUuid(),
                    pet.ownerUuid(),
                    pet.speciesId(),
                    pet.customName(),
                    pet.activeSlot(),
                    pet.activeSkin(),
                    pet.packagedAsEgg(),
                    filteredPayloads
            ));
        }
        return profile;
    }

    @Override
    public @NotNull UUID playerUuid() {
        return playerUuid;
    }

    @Override
    public @NotNull String language() {
        return language;
    }

    @Override
    public void language(final @NotNull String language) {
        Objects.requireNonNull(language, "language");
        if (language.isBlank()) throw new IllegalArgumentException("language must not be blank");
        this.language = language;
    }

    @Override
    public boolean isHideOthers() {
        return hideOthers;
    }

    @Override
    public void hideOthers(final boolean hideOthers) {
        this.hideOthers = hideOthers;
    }

    @Override
    public boolean isReduceMotion() {
        return reduceMotion;
    }

    @Override
    public void reduceMotion(final boolean reduceMotion) {
        this.reduceMotion = reduceMotion;
    }

    @Override
    public int maxActiveSlots() {
        return slotPets.length;
    }

    /**
     * Adjusts the maximum simultaneous active pet slot capacity without shrinking below occupied slots.
     */
    public void maxActiveSlots(final int maxActiveSlots) {
        if (maxActiveSlots < 1) throw new IllegalArgumentException("maxActiveSlots must be >= 1");
        synchronized (lock) {
            final CoreActivePet[] current = this.slotPets;
            if (maxActiveSlots == current.length) return;
            for (int i = maxActiveSlots; i < current.length; i++) {
                if (current[i] != null) {
                    throw new IllegalStateException("Cannot shrink maxActiveSlots below occupied slot " + i);
                }
            }
            this.slotPets = Arrays.copyOf(current, maxActiveSlots);
        }
    }

    @Override
    public @NotNull @UnmodifiableView List<ActivePet> activePets() {
        return activePetsSnapshot;
    }

    @Override
    public @Nullable ActivePet activePetInSlot(final int slot) {
        final CoreActivePet[] slots = this.slotPets;
        if (slot < 0 || slot >= slots.length) return null;
        return slots[slot];
    }

    @Override
    public @NotNull @UnmodifiableView List<PetSnapshot> ownedPets() {
        return ownedSnapshot;
    }

    @Override
    public @Nullable PetSnapshot findOwnedPet(final @NotNull UUID petUuid) {
        Objects.requireNonNull(petUuid, "petUuid");
        synchronized (lock) {
            return ownedById.get(petUuid);
        }
    }

    /**
     * Finds a live active pet summoned under {@code petUuid}, or returns {@code null} if not active.
     */
    public @Nullable CoreActivePet findActivePet(final @NotNull UUID petUuid) {
        Objects.requireNonNull(petUuid, "petUuid");
        final CoreActivePet[] slots = this.slotPets;
        for (int i = 0; i < slots.length; i++) {
            final CoreActivePet pet = slots[i];
            if (pet != null && pet.uuid().equals(petUuid)) return pet;
        }
        return null;
    }

    /**
     * Registers or updates an owned pet snapshot in this profile's collection.
     */
    public void putOwnedPet(final @NotNull PetSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        if (!snapshot.ownerUuid().equals(playerUuid)) {
            throw new IllegalArgumentException("Pet owner does not match profile playerUuid");
        }
        synchronized (lock) {
            if (snapshot.packagedAsEgg() && findActivePet(snapshot.uuid()) != null) {
                throw new IllegalStateException("Cannot mark active pet " + snapshot.uuid() + " as packaged egg");
            }
            putOwnedPetLocked(snapshot);
            refreshOwnedSnapshotLocked();
        }
    }

    /**
     * Removes an owned pet from this profile, despawning it first if currently active.
     */
    public @Nullable PetSnapshot removeOwnedPet(final @NotNull UUID petUuid) {
        Objects.requireNonNull(petUuid, "petUuid");
        synchronized (lock) {
            despawnPetLocked(petUuid);
            final PetSnapshot removed = ownedById.remove(petUuid);
            if (removed != null) {
                for (int i = 0; i < ownedBacking.size(); i++) {
                    if (ownedBacking.get(i).uuid().equals(petUuid)) {
                        ownedBacking.remove(i);
                        break;
                    }
                }
                refreshOwnedSnapshotLocked();
            }
            return removed;
        }
    }

    /**
     * Binds an active pet instance to its configured summon slot and updates its owned snapshot.
     */
    public void summonPet(final @NotNull CoreActivePet pet) {
        Objects.requireNonNull(pet, "pet");
        if (!pet.ownerUuid().equals(playerUuid)) {
            throw new IllegalArgumentException("Pet owner does not match profile playerUuid");
        }
        if (pet.isPackagedAsEgg()) throw new IllegalStateException("Cannot summon packaged pet " + pet.uuid());
        final int slot = pet.activeSlot();
        synchronized (lock) {
            if (slot < 0 || slot >= slotPets.length) {
                throw new IndexOutOfBoundsException("activeSlot out of bounds: " + slot);
            }
            if (slotPets[slot] != null) {
                throw new IllegalStateException("Active pet slot " + slot + " is already occupied");
            }
            if (findActivePet(pet.uuid()) != null) {
                throw new IllegalStateException("Pet " + pet.uuid() + " is already summoned");
            }
            slotPets[slot] = pet;
            activePetsBacking.add(pet);
            activePetsSnapshot = List.copyOf(activePetsBacking);
            putOwnedPetLocked(pet.snapshot());
            refreshOwnedSnapshotLocked();
        }
    }

    /**
     * Despawns the active pet matching {@code petUuid}, syncing its final snapshot into owned storage.
     */
    public @Nullable CoreActivePet despawnPet(final @NotNull UUID petUuid) {
        Objects.requireNonNull(petUuid, "petUuid");
        synchronized (lock) {
            return despawnPetLocked(petUuid);
        }
    }

    /**
     * Despawns the active pet occupying {@code slot}, returning it or {@code null} if empty.
     */
    public @Nullable CoreActivePet despawnSlot(final int slot) {
        synchronized (lock) {
            if (slot < 0 || slot >= slotPets.length) return null;
            final CoreActivePet existing = slotPets[slot];
            if (existing == null) return null;
            return despawnPetLocked(existing.uuid());
        }
    }

    /**
     * Despawns every currently summoned pet on this profile and syncs their final snapshots.
     */
    public void clearActivePets() {
        synchronized (lock) {
            if (activePetsBacking.isEmpty()) return;
            for (int i = activePetsBacking.size() - 1; i >= 0; i--) {
                final CoreActivePet pet = (CoreActivePet) activePetsBacking.get(i);
                pet.activeSlot(-1);
                putOwnedPetLocked(pet.snapshot());
            }
            Arrays.fill(slotPets, null);
            activePetsBacking.clear();
            activePetsSnapshot = List.of();
            refreshOwnedSnapshotLocked();
        }
    }

    /**
     * Exports this profile and all owned pets into a sparse storage record using {@code serializers}.
     */
    public @NotNull PlayerStorageRecord toStorageRecord(final @Nullable SerializerRegistry serializers) {
        synchronized (lock) {
            if (!activePetsBacking.isEmpty()) {
                for (int i = 0; i < activePetsBacking.size(); i++) {
                    final CoreActivePet active = (CoreActivePet) activePetsBacking.get(i);
                    putOwnedPetLocked(active.snapshot(serializers));
                }
                refreshOwnedSnapshotLocked();
            }
            final Map<String, byte[]> profilePayloads = serializers == null || extensions.isEmpty()
                    ? Map.of()
                    : serializers.serializeExtensions(this);

            final List<SerializedPetData> serializedPets = new ArrayList<>(ownedBacking.size());
            for (int i = 0; i < ownedBacking.size(); i++) {
                final PetSnapshot snapshot = ownedBacking.get(i);
                final CoreActivePet live = findActivePet(snapshot.uuid());
                if (live != null) {
                    serializedPets.add(live.toSerializedData(serializers));
                } else {
                    serializedPets.add(new SerializedPetData(
                            snapshot.uuid(),
                            snapshot.ownerUuid(),
                            snapshot.speciesId(),
                            snapshot.customName(),
                            snapshot.activeSlot(),
                            snapshot.activeSkin(),
                            snapshot.packagedAsEgg(),
                            filterActivePayloads(snapshot.modulePayloads(), serializers)
                    ));
                }
            }
            return new PlayerStorageRecord(
                    playerUuid,
                    language,
                    hideOthers,
                    reduceMotion,
                    profilePayloads,
                    serializedPets
            );
        }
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
        synchronized (lock) {
            for (int i = 0; i < activePetsBacking.size(); i++) activePetsBacking.get(i).clearModuleExtensions(moduleId);
        }
    }

    /**
     * Indicates whether this profile currently allocates internal storage for module extensions.
     */
    public boolean hasAllocatedExtensions() {
        return extensions.isStorageAllocated();
    }

    private @Nullable CoreActivePet despawnPetLocked(final UUID petUuid) {
        for (int i = 0; i < slotPets.length; i++) {
            final CoreActivePet pet = slotPets[i];
            if (pet == null || !pet.uuid().equals(petUuid)) continue;
            slotPets[i] = null;
            activePetsBacking.remove(pet);
            activePetsSnapshot = activePetsBacking.isEmpty() ? List.of() : List.copyOf(activePetsBacking);
            pet.activeSlot(-1);
            putOwnedPetLocked(pet.snapshot());
            refreshOwnedSnapshotLocked();
            return pet;
        }
        return null;
    }

    private void putOwnedPetLocked(final PetSnapshot snapshot) {
        final PetSnapshot previous = ownedById.put(snapshot.uuid(), snapshot);
        if (previous == null) ownedBacking.add(snapshot);
        else replaceOwnedBackingLocked(snapshot);
    }

    private void refreshOwnedSnapshotLocked() {
        ownedSnapshot = ownedBacking.isEmpty() ? List.of() : List.copyOf(ownedBacking);
    }

    private void replaceOwnedBackingLocked(final PetSnapshot snapshot) {
        for (int i = 0; i < ownedBacking.size(); i++) {
            if (ownedBacking.get(i).uuid().equals(snapshot.uuid())) {
                ownedBacking.set(i, snapshot);
                return;
            }
        }
        ownedBacking.add(snapshot);
    }

    private static Map<String, byte[]> filterActivePayloads(
            final Map<String, byte[]> payloads,
            final @Nullable SerializerRegistry serializers
    ) {
        if (payloads.isEmpty() || serializers == null || serializers.isEmpty()) return Map.of();
        Map<String, byte[]> filtered = null;
        for (final Map.Entry<String, byte[]> entry : payloads.entrySet()) {
            if (!serializers.contains(entry.getKey())) continue;
            if (filtered == null) filtered = new HashMap<>(4);
            filtered.put(entry.getKey(), entry.getValue());
        }
        return filtered == null ? Map.of() : Collections.unmodifiableMap(filtered);
    }
}
