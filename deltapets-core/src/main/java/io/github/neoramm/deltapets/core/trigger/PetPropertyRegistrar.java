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

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

/**
 * Registers navigable expression properties for {@link ActivePet} and {@link PetSpecies} into {@link PropertyRegistry}.
 */
public final class PetPropertyRegistrar {

  private static final Map<PropertyRegistry, PropertyBindings> BINDINGS =
    Collections.synchronizedMap(new WeakHashMap<>());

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
    final PropertyBindings bindings = bindingsFor(properties);
    synchronized (bindings) {
      if (!bindings.coreRegistered) {
        final TypeProperties<ActivePet> petProps = properties.define(ActivePet.class);
        if (petProps.find("name") == null) registerCorePetProperties(petProps);
        final TypeProperties<PetSpecies> speciesProps = properties.define(PetSpecies.class);
        if (speciesProps.find("id") == null) registerCoreSpeciesProperties(speciesProps);
        bindings.coreRegistered = true;
      }
      if (services != null) bindOptionalViewsLocked(properties, services, bindings);
    }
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
    final PropertyBindings bindings = bindingsFor(properties);
    synchronized (bindings) {
      bindOptionalViewsLocked(properties, services, bindings);
    }
  }

  /**
   * Clears optional progression and combat service references held for {@code properties}.
   */
  public static void unbindOptionalViews(final @NotNull PropertyRegistry properties) {
    Objects.requireNonNull(properties, "properties");
    final PropertyBindings bindings;
    synchronized (BINDINGS) {
      bindings = BINDINGS.get(properties);
    }
    if (bindings == null) return;
    synchronized (bindings) {
      bindings.progression = null;
      bindings.combat = null;
    }
  }

  private static PropertyBindings bindingsFor(final PropertyRegistry properties) {
    synchronized (BINDINGS) {
      return BINDINGS.computeIfAbsent(properties, ignored -> new PropertyBindings());
    }
  }

  private static void registerCorePetProperties(final TypeProperties<ActivePet> petProps) {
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
  }

  private static void registerCoreSpeciesProperties(final TypeProperties<PetSpecies> speciesProps) {
    speciesProps.text("id", PetSpecies::id);
    speciesProps.text("name", PetSpecies::displayName);
    speciesProps.text("category", PetSpecies::category);
    speciesProps.text("archetype", species -> species.defaultArchetype().name());
    speciesProps.text("rarity", PetSpecies::defaultRarityId);
    speciesProps.bool("tradeable", PetSpecies::isTradeable);
    speciesProps.defaultText(PetSpecies::displayName);
  }

  private static void bindOptionalViewsLocked(
    final PropertyRegistry properties,
    final ModuleServiceRegistry services,
    final PropertyBindings bindings
  ) {
    final TypeProperties<ActivePet> petProps = properties.define(ActivePet.class);

    final PetProgressionView progression = services.find(PetProgressionView.class);
    bindings.progression = progression;
    if (progression != null && !bindings.progressionRegistered) {
      if (petProps.find("level") == null) {
        petProps.number("level", pet -> {
          final PetProgressionView view = bindings.progression;
          return view == null ? 0.0 : view.level(pet);
        });
        petProps.number("xp", pet -> {
          final PetProgressionView view = bindings.progression;
          return view == null ? 0.0 : view.xp(pet);
        });
        petProps.number("required_xp", pet -> {
          final PetProgressionView view = bindings.progression;
          return view == null ? 0.0 : view.requiredXp(pet);
        });
        petProps.text("rarity", pet -> {
          final PetProgressionView view = bindings.progression;
          return view == null ? pet.species().defaultRarityId() : view.rarity(pet).id();
        });
        petProps.number("rarity_order", pet -> {
          final PetProgressionView view = bindings.progression;
          return view == null ? 0.0 : view.rarity(pet).weightOrder();
        });
      }
      bindings.progressionRegistered = true;
    }

    final PetCombatStateView combat = services.find(PetCombatStateView.class);
    bindings.combat = combat;
    if (combat != null && !bindings.combatRegistered) {
      if (petProps.find("hp") == null) {
        petProps.number("hp", pet -> {
          final PetCombatStateView view = bindings.combat;
          return view == null ? 0.0 : view.health(pet);
        });
        petProps.number("max_hp", pet -> {
          final PetCombatStateView view = bindings.combat;
          return view == null ? 0.0 : view.maxHealth(pet);
        });
        petProps.text("behavior", pet -> {
          final PetCombatStateView view = bindings.combat;
          return view == null ? "" : view.behaviorMode(pet).name();
        });
        petProps.bool("fainted", pet -> {
          final PetCombatStateView view = bindings.combat;
          return view != null && view.isFainted(pet);
        });
      }
      bindings.combatRegistered = true;
    }
  }

  private static final class PropertyBindings {
    private boolean coreRegistered;
    private boolean progressionRegistered;
    private boolean combatRegistered;
    private volatile @Nullable PetProgressionView progression;
    private volatile @Nullable PetCombatStateView combat;
  }
}
