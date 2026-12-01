package io.github.neoramm.deltapets.api.trigger;

import io.github.neoramm.deltapets.api.model.ActivePet;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Objects;

/**
 * Reusable zero-allocation scratch container for scanning active multi-slot pets inside trigger evaluations.
 */
public final class PetSlotScan {

  private static final int DEFAULT_CAPACITY = 8;

  private ActivePet[] pets;
  private int count;

  /**
   * Creates a scratch scan container sized with the default slot capacity.
   */
  public PetSlotScan() {
    this(DEFAULT_CAPACITY);
  }

  /**
   * Creates a scratch scan container preallocated for at least {@code initialCapacity} pets.
   */
  public PetSlotScan(final int initialCapacity) {
    if (initialCapacity < 1) throw new IllegalArgumentException("initialCapacity must be >= 1");
    this.pets = new ActivePet[initialCapacity];
  }

  /**
   * Returns the number of active pets currently recorded in this scan.
   */
  public int count() {
    return count;
  }

  /**
   * Checks whether no active pets are currently recorded in this scan.
   */
  public boolean isEmpty() {
    return count == 0;
  }

  /**
   * Returns the recorded active pet at the given zero-based scan index.
   */
  public @NotNull ActivePet pet(final int index) {
    Objects.checkIndex(index, count);
    return pets[index];
  }

  /**
   * Appends an active pet to this scan for the current trigger evaluation.
   */
  public void add(final @NotNull ActivePet pet) {
    Objects.requireNonNull(pet, "pet");
    if (count == pets.length) pets = Arrays.copyOf(pets, pets.length << 1);
    pets[count++] = pet;
  }

  /**
   * Clears stored pet references so pooled trigger contexts do not retain stale instances.
   */
  public void reset() {
    if (count == 0) return;
    Arrays.fill(pets, 0, count, null);
    count = 0;
  }
}
