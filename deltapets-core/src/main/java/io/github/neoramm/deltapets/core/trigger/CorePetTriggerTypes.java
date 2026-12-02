package io.github.neoramm.deltapets.core.trigger;

import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.trigger.PetKeys;
import io.github.neoramm.deltapets.api.trigger.PetTriggerTypes;
import io.github.neoramm.triggerengine.core.api.ContextKey;
import io.github.neoramm.triggerengine.core.api.KeyRegistry;
import io.github.neoramm.triggerengine.core.api.NumberKey;
import io.github.neoramm.triggerengine.core.api.SubjectResolver;
import io.github.neoramm.triggerengine.core.api.TriggerType;
import io.github.neoramm.triggerengine.core.api.TriggerTypeRegistry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Registers all fourteen {@link PetTriggerTypes} on a {@link TriggerTypeRegistry} with owner subject resolution.
 */
public final class CorePetTriggerTypes implements PetTriggerTypes {

    private final TriggerType petSummon;
    private final TriggerType petDespawn;
    private final TriggerType petInteract;
    private final TriggerType petPetting;
    private final TriggerType petLevelUp;
    private final TriggerType petEvolve;
    private final TriggerType petPrestige;
    private final TriggerType petFeed;
    private final TriggerType petSignal;
    private final TriggerType petMount;
    private final TriggerType petDismount;
    private final TriggerType petDuelStart;
    private final TriggerType petDuelWin;
    private final TriggerType petLowHealth;

    private CorePetTriggerTypes(
            final TriggerTypeRegistry types,
            final KeyRegistry keys,
            final PetKeys petKeys
    ) {
        final ContextKey<?> playerKey = keys.findRef("player");
        final SubjectResolver ownerSubject = ctx -> {
            final ActivePet pet = ctx.get(petKeys.pet());
            return pet == null ? null : pet.ownerUuid();
        };

        this.petSummon = register(
                types, "pet-summon", ownerSubject, playerKey, petKeys,
                petKeys.petSlot(), petKeys.petRarity(), petKeys.petLevel(), petKeys.petGrade()
        );
        this.petDespawn = register(
                types, "pet-despawn", ownerSubject, playerKey, petKeys,
                petKeys.petSlot(), petKeys.petRarity(), petKeys.petLevel(), petKeys.petGrade()
        );
        this.petInteract = register(
                types, "pet-interact", ownerSubject, playerKey, petKeys,
                petKeys.petSlot(), petKeys.petLevel(), petKeys.petRarity(), petKeys.petHappiness()
        );
        this.petPetting = register(
                types, "pet-petting", ownerSubject, playerKey, petKeys,
                petKeys.petSlot(), petKeys.petLevel(), petKeys.petHappiness()
        );
        this.petLevelUp = register(
                types, "pet-level-up", ownerSubject, playerKey, petKeys,
                petKeys.petLevel(), petKeys.petRarity(), petKeys.petSlot()
        );
        this.petEvolve = register(
                types, "pet-evolve", ownerSubject, playerKey, petKeys,
                petKeys.petLevel(), petKeys.petRarity(), petKeys.petSlot()
        );
        this.petPrestige = register(
                types, "pet-prestige", ownerSubject, playerKey, petKeys,
                petKeys.petLevel(), petKeys.petRarity(), petKeys.petGrade(), petKeys.petSlot()
        );
        this.petFeed = register(
                types, "pet-feed", ownerSubject, playerKey, petKeys,
                petKeys.petLevel(), petKeys.petHunger(), petKeys.petHappiness(), petKeys.petSlot()
        );
        this.petSignal = register(
                types, "pet-signal", ownerSubject, playerKey, petKeys,
                petKeys.petLevel(), petKeys.petRarity(), petKeys.petGrade(),
                petKeys.petHappiness(), petKeys.petHunger(), petKeys.petSlot()
        );
        this.petMount = register(
                types, "pet-mount", ownerSubject, playerKey, petKeys,
                petKeys.petSlot(), petKeys.petLevel()
        );
        this.petDismount = register(
                types, "pet-dismount", ownerSubject, playerKey, petKeys,
                petKeys.petSlot(), petKeys.petLevel()
        );
        this.petDuelStart = register(
                types, "pet-duel-start", ownerSubject, playerKey, petKeys,
                petKeys.petLevel(), petKeys.petRarity(), petKeys.petGrade(), petKeys.petSlot()
        );
        this.petDuelWin = register(
                types, "pet-duel-win", ownerSubject, playerKey, petKeys,
                petKeys.petLevel(), petKeys.petRarity(), petKeys.petGrade(), petKeys.petSlot()
        );
        this.petLowHealth = register(
                types, "pet-low-health", ownerSubject, playerKey, petKeys,
                petKeys.petLevel(), petKeys.petRarity(), petKeys.petSlot()
        );
    }

    /**
     * Registers all 14 pet trigger types on {@code types} before the registry freezes on {@code beginLoad()}.
     */
    public static @NotNull CorePetTriggerTypes register(
            final @NotNull TriggerTypeRegistry types,
            final @NotNull KeyRegistry keys,
            final @NotNull PetKeys petKeys
    ) {
        Objects.requireNonNull(types, "types");
        Objects.requireNonNull(keys, "keys");
        Objects.requireNonNull(petKeys, "petKeys");
        return new CorePetTriggerTypes(types, keys, petKeys);
    }

    @Override
    public @NotNull TriggerType petSummon() {
        return petSummon;
    }

    @Override
    public @NotNull TriggerType petDespawn() {
        return petDespawn;
    }

    @Override
    public @NotNull TriggerType petInteract() {
        return petInteract;
    }

    @Override
    public @NotNull TriggerType petPetting() {
        return petPetting;
    }

    @Override
    public @NotNull TriggerType petLevelUp() {
        return petLevelUp;
    }

    @Override
    public @NotNull TriggerType petEvolve() {
        return petEvolve;
    }

    @Override
    public @NotNull TriggerType petPrestige() {
        return petPrestige;
    }

    @Override
    public @NotNull TriggerType petFeed() {
        return petFeed;
    }

    @Override
    public @NotNull TriggerType petSignal() {
        return petSignal;
    }

    @Override
    public @NotNull TriggerType petMount() {
        return petMount;
    }

    @Override
    public @NotNull TriggerType petDismount() {
        return petDismount;
    }

    @Override
    public @NotNull TriggerType petDuelStart() {
        return petDuelStart;
    }

    @Override
    public @NotNull TriggerType petDuelWin() {
        return petDuelWin;
    }

    @Override
    public @NotNull TriggerType petLowHealth() {
        return petLowHealth;
    }

    private static TriggerType register(
            final TriggerTypeRegistry types,
            final String name,
            final SubjectResolver subject,
            final @Nullable ContextKey<?> playerKey,
            final PetKeys petKeys,
            final NumberKey... providedNumbers
    ) {
        return types.register(name, builder -> {
            if (playerKey != null) builder.provides(petKeys.pet(), petKeys.petSpecies(), playerKey);
            else builder.provides(petKeys.pet(), petKeys.petSpecies());
            builder.provides(providedNumbers);
            builder.subject(subject);
        });
    }
}
