package io.github.neoramm.deltapets.core.trigger;

import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.PetSpecies;
import io.github.neoramm.deltapets.api.progression.PetCombatStateView;
import io.github.neoramm.deltapets.api.progression.PetProgressionView;
import io.github.neoramm.deltapets.core.module.ModuleServiceRegistry;
import io.github.neoramm.triggerengine.core.expr.PropertyRegistry;
import io.github.neoramm.triggerengine.core.expr.TypeProperties;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Registers navigable expression properties for {@link ActivePet} and {@link PetSpecies} into {@link PropertyRegistry}.
 */
public final class PetPropertyRegistrar {

    private PetPropertyRegistrar() {
    }

    /**
     * Registers core pet properties and binds optional progression or combat views when active in {@code services}.
     */
    public static void registerAll(
            final @NotNull PropertyRegistry properties,
            final @Nullable ModuleServiceRegistry services
    ) {
        Objects.requireNonNull(properties, "properties");
        final TypeProperties<ActivePet> petProps = properties.define(ActivePet.class);
        petProps.text("name", ActivePet::displayName);
        petProps.text("id", pet -> pet.species().id());
        petProps.text("species", pet -> pet.species().displayName());
        petProps.text("category", pet -> pet.species().category());
        petProps.text("archetype", pet -> pet.archetype().name());
        petProps.text("skin", pet -> pet.activeSkin() == null ? "" : pet.activeSkin());
        petProps.text("movement", pet -> pet.movementMode().name());
        petProps.number("slot", ActivePet::activeSlot);
        petProps.bool("mounted", ActivePet::isMounted);
        petProps.bool("sitting", ActivePet::isSitting);
        petProps.bool("roaming", ActivePet::isRoaming);
        petProps.bool("hidden", ActivePet::isHidden);
        petProps.bool("flipped", ActivePet::isFlipped);
        petProps.bool("silent", ActivePet::isSilent);
        petProps.bool("glowing", ActivePet::isGlowing);
        petProps.defaultText(ActivePet::displayName);

        final TypeProperties<PetSpecies> speciesProps = properties.define(PetSpecies.class);
        speciesProps.text("id", PetSpecies::id);
        speciesProps.text("name", PetSpecies::displayName);
        speciesProps.text("category", PetSpecies::category);
        speciesProps.text("archetype", species -> species.defaultArchetype().name());
        speciesProps.text("rarity", PetSpecies::defaultRarityId);
        speciesProps.bool("tradeable", PetSpecies::isTradeable);
        speciesProps.defaultText(PetSpecies::displayName);

        if (services != null) bindOptionalViews(properties, services);
    }

    /**
     * Binds progression and combat expression properties when their respective service views are registered.
     */
    public static void bindOptionalViews(
            final @NotNull PropertyRegistry properties,
            final @NotNull ModuleServiceRegistry services
    ) {
        Objects.requireNonNull(properties, "properties");
        Objects.requireNonNull(services, "services");
        final TypeProperties<ActivePet> petProps = properties.define(ActivePet.class);

        final PetProgressionView progression = services.find(PetProgressionView.class);
        if (progression != null) {
            petProps.number("level", progression::level);
            petProps.number("xp", progression::xp);
            petProps.number("required_xp", progression::requiredXp);
            petProps.text("rarity", pet -> progression.rarity(pet).id());
            petProps.number("rarity_order", pet -> progression.rarity(pet).weightOrder());
        }

        final PetCombatStateView combat = services.find(PetCombatStateView.class);
        if (combat != null) {
            petProps.number("hp", combat::health);
            petProps.number("max_hp", combat::maxHealth);
            petProps.text("behavior", pet -> combat.behaviorMode(pet).name());
            petProps.bool("fainted", combat::isFainted);
        }
    }
}
