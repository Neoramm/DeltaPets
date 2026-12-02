package io.github.neoramm.deltapets.core.trigger;

import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.PetSpecies;
import io.github.neoramm.deltapets.api.trigger.PetKeys;
import io.github.neoramm.deltapets.api.trigger.PetSlotScan;
import io.github.neoramm.triggerengine.core.api.ContextKey;
import io.github.neoramm.triggerengine.core.api.KeyRegistry;
import io.github.neoramm.triggerengine.core.api.NumberKey;
import io.github.neoramm.triggerengine.core.api.ScratchKey;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Registers and exposes DeltaPets {@link PetKeys} against a {@code trigger-engine} {@link KeyRegistry}.
 */
public final class CorePetKeys implements PetKeys {

    private final ContextKey<ActivePet> pet;
    private final ContextKey<PetSpecies> petSpecies;
    private final NumberKey petLevel;
    private final NumberKey petRarity;
    private final NumberKey petGrade;
    private final NumberKey petHappiness;
    private final NumberKey petHunger;
    private final NumberKey petSlot;
    private final ScratchKey<PetSlotScan> slotScan;

    private CorePetKeys(final KeyRegistry keys) {
        if (keys.isFrozen()) {
            throw new IllegalStateException("KeyRegistry is already frozen; register PetKeys before beginLoad()");
        }
        this.pet = keys.ref("pet", ActivePet.class);
        this.petSpecies = keys.ref("pet_species", PetSpecies.class);
        this.petLevel = keys.number("pet_level");
        this.petRarity = keys.number("pet_rarity");
        this.petGrade = keys.number("pet_grade");
        this.petHappiness = keys.number("pet_happiness");
        this.petHunger = keys.number("pet_hunger");
        this.petSlot = keys.number("pet_slot");
        this.slotScan = keys.scratch("pet_slot_scan", PetSlotScan::new);
    }

    /**
     * Registers all pet context, numeric, and scratch keys on {@code keys} before registry freeze.
     */
    public static @NotNull CorePetKeys register(final @NotNull KeyRegistry keys) {
        Objects.requireNonNull(keys, "keys");
        return new CorePetKeys(keys);
    }

    @Override
    public @NotNull ContextKey<ActivePet> pet() {
        return pet;
    }

    @Override
    public @NotNull ContextKey<PetSpecies> petSpecies() {
        return petSpecies;
    }

    @Override
    public @NotNull NumberKey petLevel() {
        return petLevel;
    }

    @Override
    public @NotNull NumberKey petRarity() {
        return petRarity;
    }

    @Override
    public @NotNull NumberKey petGrade() {
        return petGrade;
    }

    @Override
    public @NotNull NumberKey petHappiness() {
        return petHappiness;
    }

    @Override
    public @NotNull NumberKey petHunger() {
        return petHunger;
    }

    @Override
    public @NotNull NumberKey petSlot() {
        return petSlot;
    }

    @Override
    public @NotNull ScratchKey<PetSlotScan> slotScan() {
        return slotScan;
    }
}
