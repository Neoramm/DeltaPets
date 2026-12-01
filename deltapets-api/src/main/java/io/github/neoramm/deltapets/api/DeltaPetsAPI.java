package io.github.neoramm.deltapets.api;

import io.github.neoramm.deltapets.api.animation.PetAnimationProvider;
import io.github.neoramm.deltapets.api.animation.PlayerAnimationProvider;
import io.github.neoramm.deltapets.api.boost.BoostProvider;
import io.github.neoramm.deltapets.api.boost.BoostType;
import io.github.neoramm.deltapets.api.economy.CurrencyProvider;
import io.github.neoramm.deltapets.api.integration.CustomItemResolver;
import io.github.neoramm.deltapets.api.integration.PetPlaceholderProvider;
import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.PetRarity;
import io.github.neoramm.deltapets.api.model.PetSpecies;
import io.github.neoramm.deltapets.api.model.PlayerPetProfile;
import io.github.neoramm.deltapets.api.progression.XpSourceAdapter;
import io.github.neoramm.deltapets.api.protection.ProtectionProvider;
import io.github.neoramm.deltapets.api.render.PetRendererFactory;
import io.github.neoramm.deltapets.api.storage.SerializedPetData;
import io.github.neoramm.triggerengine.core.runtime.TriggerEngine;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnmodifiableView;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Primary public entry point for querying pet profiles, species, multipliers, and registering external adapters.
 */
public interface DeltaPetsAPI {

  /**
   * Retrieves the cached or loaded pet profile for the given player, or {@code null} if unavailable.
   */
  @Nullable PlayerPetProfile profile(final @NotNull UUID playerUuid);

  /**
   * Returns an unmodifiable view of the player's currently summoned pets.
   */
  @NotNull
  @UnmodifiableView
  List<ActivePet> activePets(final @NotNull UUID playerUuid);

  /**
   * Looks up a registered pet species definition by its identifier, or {@code null} if unknown.
   */
  @Nullable PetSpecies species(final @NotNull String speciesId);

  /**
   * Returns an unmodifiable view of every pet species definition registered in the catalog.
   */
  @NotNull
  @UnmodifiableView
  Collection<PetSpecies> allSpecies();

  /**
   * Looks up a registered pet rarity tier by its identifier, or {@code null} if unknown.
   */
  @Nullable PetRarity rarity(final @NotNull String rarityId);

  /**
   * Returns an unmodifiable set containing the identifiers of all enabled feature modules.
   */
  @NotNull
  @UnmodifiableView
  Set<String> activeModules();

  /**
   * Checks whether the feature module identified by {@code moduleId} is currently enabled.
   */
  boolean isModuleEnabled(final @NotNull String moduleId);

  /**
   * Packages an owned pet into a tradeable egg item asynchronously.
   */
  @NotNull CompletableFuture<ItemStack> packagePetToEgg(final @NotNull UUID petUuid);

  /**
   * Extracts serialized pet data from an egg item, or returns {@code null} if the item is not a pet egg.
   */
  @Nullable SerializedPetData readPetEgg(final @NotNull ItemStack item);

  /**
   * Computes the combined multiplier for the given player and boost category across all providers.
   */
  double combinedMultiplier(final @NotNull UUID playerUuid, final @NotNull BoostType type);

  /**
   * Returns the trigger engine instance used for pet reactive triggers, or {@code null} when unavailable.
   */
  @Nullable TriggerEngine triggerEngine();

  /**
   * Registers a renderer factory under {@code id} to handle pet visual rendering backends.
   */
  void registerRenderer(final @NotNull String id, final @NotNull PetRendererFactory factory);

  /**
   * Registers a pet animation provider under {@code id} for playing model animations on pets.
   */
  void registerPetAnimator(final @NotNull String id, final @NotNull PetAnimationProvider provider);

  /**
   * Registers a player animation provider under {@code id} for synchronized interaction animations.
   */
  void registerPlayerAnimator(final @NotNull String id, final @NotNull PlayerAnimationProvider provider);

  /**
   * Registers an experience source adapter under {@code id} to scale pet XP gains.
   */
  void registerXpSource(final @NotNull String id, final @NotNull XpSourceAdapter adapter);

  /**
   * Registers a currency provider under {@code id} for economy integrations and pet transactions.
   */
  void registerCurrency(final @NotNull String id, final @NotNull CurrencyProvider provider);

  /**
   * Registers a protection provider under {@code id} to enforce region flags for pet actions.
   */
  void registerProtection(final @NotNull String id, final @NotNull ProtectionProvider provider);

  /**
   * Registers a boost provider under {@code id} to contribute additive player multipliers.
   */
  void registerBoostProvider(final @NotNull String id, final @NotNull BoostProvider provider);

  /**
   * Registers a placeholder provider under {@code id} to expose pet placeholders externally.
   */
  void registerPlaceholderProvider(final @NotNull String id, final @NotNull PetPlaceholderProvider provider);

  /**
   * Registers a custom item resolver under {@code id} to resolve namespaced external items.
   */
  void registerCustomItemResolver(final @NotNull String id, final @NotNull CustomItemResolver resolver);
}
