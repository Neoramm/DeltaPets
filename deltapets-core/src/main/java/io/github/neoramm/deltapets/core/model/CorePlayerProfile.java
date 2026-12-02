package io.github.neoramm.deltapets.core.model;

import io.github.neoramm.deltapets.api.extension.ExtensionHolder;
import io.github.neoramm.deltapets.api.extension.ExtensionKey;
import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.PetSnapshot;
import io.github.neoramm.deltapets.api.model.PlayerPetProfile;
import io.github.neoramm.deltapets.api.storage.ModuleDataSerializer;
import io.github.neoramm.deltapets.api.storage.SerializedPetData;
import io.github.neoramm.deltapets.core.extension.SparseExtensionMap;
import io.github.neoramm.deltapets.storage.spi.PlayerStorageRecord;
import io.github.neoramm.deltapets.storage.spi.SerializerRegistry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnmodifiableView;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Player pet profile managing preferences, zero-allocation indexed active slots, owned pets, and sparse extensions.
 */
public final class CorePlayerProfile implements PlayerPetProfile {

  private static final VarHandle SLOT_PETS_ELEMENT =
    MethodHandles.arrayElementVarHandle(CoreActivePet[].class);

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
    return (CoreActivePet) SLOT_PETS_ELEMENT.getVolatile(slots, slot);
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
      final CoreActivePet pet = (CoreActivePet) SLOT_PETS_ELEMENT.getVolatile(slots, i);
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
      SLOT_PETS_ELEMENT.setVolatile(slotPets, slot, pet);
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
      for (int i = 0; i < slotPets.length; i++) SLOT_PETS_ELEMENT.setVolatile(slotPets, i, null);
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
   * Hydrates newly enabled module payloads from {@code record} without overwriting existing live state.
   */
  public void mergeModulePayloads(
    final @NotNull PlayerStorageRecord record,
    final @NotNull Set<String> targetModules,
    final @Nullable SerializerRegistry serializers
  ) {
    Objects.requireNonNull(record, "record");
    Objects.requireNonNull(targetModules, "targetModules");
    if (serializers == null || serializers.isEmpty() || targetModules.isEmpty()) return;

    if (!record.modulePayloads().isEmpty()) {
      final Map<String, byte[]> missingProfile = filterMissingPayloads(
        record.modulePayloads(),
        targetModules,
        serializers,
        this
      );
      if (!missingProfile.isEmpty()) serializers.deserializeExtensions(missingProfile, this);
    }

    final List<SerializedPetData> pets = record.pets();
    if (pets.isEmpty()) return;
    synchronized (lock) {
      boolean updatedOwned = false;
      for (int i = 0; i < pets.size(); i++) {
        final SerializedPetData petData = pets.get(i);
        final CoreActivePet live = findActivePet(petData.petUuid());
        final PetSnapshot existingSnapshot = ownedById.get(petData.petUuid());
        if (live == null && existingSnapshot == null) continue;
        final Map<String, byte[]> incoming = petData.modulePayloads();
        if (incoming.isEmpty()) continue;

        if (live != null) {
          final Map<String, byte[]> missingLive = filterMissingPayloads(incoming, targetModules, serializers, live);
          if (!missingLive.isEmpty()) serializers.deserializeExtensions(missingLive, live);
        }

        if (existingSnapshot != null) {
          final Map<String, byte[]> mergedPayloads = mergeSnapshotPayloads(
            existingSnapshot.modulePayloads(),
            incoming,
            targetModules,
            serializers
          );
          if (mergedPayloads != null) {
            putOwnedPetLocked(new PetSnapshot(
              existingSnapshot.uuid(),
              existingSnapshot.ownerUuid(),
              existingSnapshot.speciesId(),
              existingSnapshot.customName(),
              existingSnapshot.activeSlot(),
              existingSnapshot.activeSkin(),
              existingSnapshot.packagedAsEgg(),
              mergedPayloads
            ));
            updatedOwned = true;
          }
        }
      }
      if (updatedOwned) refreshOwnedSnapshotLocked();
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
      SLOT_PETS_ELEMENT.setVolatile(slotPets, i, null);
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

  private static Map<String, byte[]> filterMissingPayloads(
    final Map<String, byte[]> payloads,
    final Set<String> targetModules,
    final SerializerRegistry serializers,
    final ExtensionHolder target
  ) {
    Map<String, byte[]> filtered = null;
    for (final Map.Entry<String, byte[]> entry : payloads.entrySet()) {
      final String compositeKey = entry.getKey();
      final String moduleId = SerializerRegistry.moduleIdOf(compositeKey);
      if (moduleId == null || !targetModules.contains(moduleId)) continue;
      final ModuleDataSerializer<?> serializer = serializers.find(compositeKey);
      if (serializer == null || target.hasExtension(serializer.key())) continue;
      if (filtered == null) filtered = new HashMap<>(4);
      filtered.put(compositeKey, entry.getValue());
    }
    return filtered == null ? Map.of() : Collections.unmodifiableMap(filtered);
  }

  private static @Nullable Map<String, byte[]> mergeSnapshotPayloads(
    final Map<String, byte[]> existing,
    final Map<String, byte[]> incoming,
    final Set<String> targetModules,
    final SerializerRegistry serializers
  ) {
    Map<String, byte[]> merged = null;
    for (final Map.Entry<String, byte[]> entry : incoming.entrySet()) {
      final String compositeKey = entry.getKey();
      final String moduleId = SerializerRegistry.moduleIdOf(compositeKey);
      if (moduleId == null || !targetModules.contains(moduleId)) continue;
      if (!serializers.contains(compositeKey) || existing.containsKey(compositeKey)) continue;
      if (merged == null) {
        merged = new HashMap<>(existing.size() + 4);
        merged.putAll(existing);
      }
      merged.put(compositeKey, entry.getValue());
    }
    return merged == null ? null : Collections.unmodifiableMap(merged);
  }
}
