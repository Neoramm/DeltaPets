package io.github.neoramm.deltapets.core.trigger;

import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.PetRarity;
import io.github.neoramm.deltapets.api.progression.PetProgressionView;
import io.github.neoramm.deltapets.api.trigger.PetKeys;
import io.github.neoramm.deltapets.core.config.RaritiesConfig;
import io.github.neoramm.deltapets.core.module.ModuleServiceRegistry;
import io.github.neoramm.triggerengine.core.api.ContextKey;
import io.github.neoramm.triggerengine.core.api.TriggerType;
import io.github.neoramm.triggerengine.core.runtime.CompiledGraph;
import io.github.neoramm.triggerengine.core.runtime.ContextBinder;
import io.github.neoramm.triggerengine.core.runtime.TriggerContext;
import io.github.neoramm.triggerengine.core.runtime.TriggerEngine;
import io.github.neoramm.triggerengine.core.runtime.impl.DefaultTriggerEngine;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Guarded reactive event dispatcher that skips context population when no compiled triggers listen to a type.
 */
public final class PetTriggerDispatcher {

  private final TriggerEngine engine;
  private final PetKeys petKeys;
  private final @Nullable ModuleServiceRegistry services;
  private final @Nullable ContextKey<?> playerKey;
  private final ContextBinder<ActivePet> defaultPetBinder;
  private volatile @Nullable Supplier<RaritiesConfig> raritiesSupplier;
  private volatile Function<UUID, @Nullable Player> playerLookup;

  /**
   * Creates a dispatcher targeting {@code engine} using {@code petKeys} and optional modular service lookups.
   */
  public PetTriggerDispatcher(
    final @NotNull TriggerEngine engine,
    final @NotNull PetKeys petKeys,
    final @Nullable ModuleServiceRegistry services
  ) {
    this(engine, petKeys, services, null, defaultPlayerLookup());
  }

  /**
   * Creates a dispatcher with explicit rarity fallback and owner player lookup functions.
   */
  public PetTriggerDispatcher(
    final @NotNull TriggerEngine engine,
    final @NotNull PetKeys petKeys,
    final @Nullable ModuleServiceRegistry services,
    final @Nullable Supplier<RaritiesConfig> raritiesSupplier,
    final @NotNull Function<UUID, @Nullable Player> playerLookup
  ) {
    this.engine = Objects.requireNonNull(engine, "engine");
    this.petKeys = Objects.requireNonNull(petKeys, "petKeys");
    this.services = services;
    this.playerKey = engine.keys().findRef("player");
    this.raritiesSupplier = raritiesSupplier;
    this.playerLookup = Objects.requireNonNull(playerLookup, "playerLookup");
    this.defaultPetBinder = (pet, ctx) -> {
      bindPetContext(
        ctx,
        this.petKeys,
        this.playerKey,
        pet,
        this.services,
        this.raritiesSupplier,
        this.playerLookup,
        false
      );
      return true;
    };
  }

  void updateLookups(
    final @Nullable Supplier<RaritiesConfig> raritiesSupplier,
    final @Nullable Function<UUID, @Nullable Player> playerLookup
  ) {
    if (raritiesSupplier != null) this.raritiesSupplier = raritiesSupplier;
    if (playerLookup != null) this.playerLookup = playerLookup;
  }

  /**
   * Resolves online Bukkit players by UUID when a server instance is active.
   */
  @ApiStatus.Internal
  public static @NotNull Function<UUID, @Nullable Player> defaultPlayerLookup() {
    return uuid -> Bukkit.getServer() == null ? null : Bukkit.getPlayer(uuid);
  }

  static void bindPetContext(
    final TriggerContext ctx,
    final PetKeys petKeys,
    final @Nullable ContextKey<?> playerKey,
    final ActivePet pet,
    final @Nullable ModuleServiceRegistry services,
    final @Nullable Supplier<RaritiesConfig> raritiesSupplier,
    final @Nullable Function<UUID, @Nullable Player> playerLookup,
    final boolean resetDerivedNumbers
  ) {
    ctx.set(petKeys.pet(), pet)
      .set(petKeys.petSpecies(), pet.species())
      .setNumber(petKeys.petSlot(), pet.activeSlot());
    if (playerKey != null && ctx.get(playerKey) == null) bindOwnerPlayer(ctx, playerKey, pet.ownerUuid(), playerLookup);
    final PetProgressionView progression = services == null ? null : services.find(PetProgressionView.class);
    if (progression != null) {
      ctx.setNumber(petKeys.petLevel(), progression.level(pet));
      ctx.setNumber(petKeys.petRarity(), progression.rarity(pet).weightOrder());
    } else if (resetDerivedNumbers || raritiesSupplier != null) {
      ctx.setNumber(petKeys.petLevel(), 0.0);
      ctx.setNumber(petKeys.petRarity(), resolveDefaultRarityOrder(pet, raritiesSupplier));
    }
    if (resetDerivedNumbers) {
      ctx.setNumber(petKeys.petGrade(), 0.0);
      ctx.setNumber(petKeys.petHappiness(), 0.0);
      ctx.setNumber(petKeys.petHunger(), 0.0);
    }
  }

  static void bindOwnerPlayer(
    final TriggerContext ctx,
    final ContextKey<?> playerKey,
    final UUID ownerUuid,
    final @Nullable Function<UUID, @Nullable Player> playerLookup
  ) {
    if (playerKey.type() == UUID.class) {
      setRefUnchecked(ctx, playerKey, ownerUuid);
      return;
    }
    if (playerLookup == null) return;
    final Player owner = playerLookup.apply(ownerUuid);
    if (owner != null && playerKey.type().isInstance(owner)) setRefUnchecked(ctx, playerKey, owner);
  }

  @SuppressWarnings("unchecked")
  private static void setRefUnchecked(
    final TriggerContext ctx,
    final ContextKey<?> key,
    final Object value
  ) {
    ctx.set((ContextKey<Object>) key, value);
  }

  private static double resolveDefaultRarityOrder(
    final ActivePet pet,
    final @Nullable Supplier<RaritiesConfig> raritiesSupplier
  ) {
    if (raritiesSupplier == null) return 0.0;
    final RaritiesConfig rarities = raritiesSupplier.get();
    if (rarities == null) return 0.0;
    final PetRarity rarity = rarities.find(pet.species().defaultRarityId());
    return rarity == null ? 0.0 : rarity.weightOrder();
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
