package io.github.neoramm.deltapets.core.trigger;

import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.PetRarity;
import io.github.neoramm.deltapets.api.progression.PetProgressionView;
import io.github.neoramm.deltapets.api.trigger.PetKeys;
import io.github.neoramm.deltapets.core.module.ModuleServiceRegistry;
import io.github.neoramm.triggerengine.core.api.TriggerType;
import io.github.neoramm.triggerengine.core.runtime.CompiledGraph;
import io.github.neoramm.triggerengine.core.runtime.ContextBinder;
import io.github.neoramm.triggerengine.core.runtime.TriggerContext;
import io.github.neoramm.triggerengine.core.runtime.TriggerEngine;
import io.github.neoramm.triggerengine.core.runtime.impl.DefaultTriggerEngine;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Guarded reactive event dispatcher that skips context population when no compiled triggers listen to a type.
 */
public final class PetTriggerDispatcher {

    private final TriggerEngine engine;
    private final PetKeys petKeys;
    private final @Nullable ModuleServiceRegistry services;
    private final ContextBinder<ActivePet> defaultPetBinder;

    /**
     * Creates a dispatcher targeting {@code engine} using {@code petKeys} and optional modular service lookups.
     */
    public PetTriggerDispatcher(
            final @NotNull TriggerEngine engine,
            final @NotNull PetKeys petKeys,
            final @Nullable ModuleServiceRegistry services
    ) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.petKeys = Objects.requireNonNull(petKeys, "petKeys");
        this.services = services;
        this.defaultPetBinder = (pet, ctx) -> {
            ctx.set(this.petKeys.pet(), pet)
                    .set(this.petKeys.petSpecies(), pet.species())
                    .setNumber(this.petKeys.petSlot(), pet.activeSlot());
            if (this.services != null) {
                final PetProgressionView progression = this.services.find(PetProgressionView.class);
                if (progression != null) {
                    ctx.setNumber(this.petKeys.petLevel(), progression.level(pet));
                    final PetRarity rarity = progression.rarity(pet);
                    ctx.setNumber(this.petKeys.petRarity(), rarity.weightOrder());
                }
            }
            return true;
        };
    }

    /**
     * Checks in O(1) whether at least one active compiled trigger listens to {@code type}.
     */
    public boolean isActive(final @NotNull TriggerType type) {
        Objects.requireNonNull(type, "type");
        if (engine instanceof final DefaultTriggerEngine defaultEngine) return defaultEngine.isActive(type);
        final CompiledGraph graph = engine.graph();
        return graph != null && !graph.bucket(type).isEmpty();
    }

    /**
     * Fires a pet trigger event using the default pet context binder when {@code type} has active listeners.
     */
    public boolean fire(final @NotNull TriggerType type, final @NotNull ActivePet pet) {
        Objects.requireNonNull(pet, "pet");
        return fire(type, pet, defaultPetBinder);
    }

    /**
     * Fires a trigger event with a custom context binder, skipping context allocation if {@code type} is inactive.
     */
    public <E> boolean fire(
            final @NotNull TriggerType type,
            final @NotNull E event,
            final @NotNull ContextBinder<E> binder
    ) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(event, "event");
        Objects.requireNonNull(binder, "binder");
        if (!isActive(type)) return false;
        if (engine instanceof final DefaultTriggerEngine defaultEngine) return defaultEngine.fire(type, event, binder);
        if (engine.graph() == null) return false;
        final TriggerContext ctx = new TriggerContext(engine.keys().layout(0), 0);
        ctx.prepare(type);
        if (!binder.bind(event, ctx)) return false;
        engine.dispatcher().fire(type, ctx);
        binder.apply(event, ctx);
        return ctx.isCancelled();
    }
}
