package io.github.neoramm.deltapets.core.runtime;

import io.github.neoramm.deltapets.api.DeltaPetsAPI;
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
import io.github.neoramm.deltapets.core.config.PetCatalogLoader;
import io.github.neoramm.deltapets.core.config.RaritiesConfig;
import io.github.neoramm.deltapets.core.nbt.PetEggCodec;
import io.github.neoramm.deltapets.core.registry.ProviderRegistry;
import io.github.neoramm.triggerengine.core.runtime.TriggerEngine;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnmodifiableView;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Core {@link DeltaPetsAPI} implementation delegating queries and provider registrations to runtime state.
 */
public final class CoreDeltaPetsAPI implements DeltaPetsAPI {

  private final ProviderRegistry providers;
  private final Function<UUID, @Nullable PlayerPetProfile> profileLookup;
  private final Supplier<PetCatalogLoader.Catalog> catalogSupplier;
  private final Supplier<RaritiesConfig> raritiesSupplier;
  private final Supplier<Set<String>> activeModulesSupplier;
  private final Supplier<@Nullable TriggerEngine> triggerEngineSupplier;
  private final Function<UUID, CompletableFuture<ItemStack>> eggPackager;
  private final BiFunction<ItemStack, Set<String>, @Nullable SerializedPetData> eggReader;

  /**
   * Creates a public API facade backed by runtime state suppliers and provider registry.
   */
  public CoreDeltaPetsAPI(
    final @NotNull ProviderRegistry providers,
    final @NotNull Function<UUID, @Nullable PlayerPetProfile> profileLookup,
    final @NotNull Supplier<PetCatalogLoader.Catalog> catalogSupplier,
    final @NotNull Supplier<RaritiesConfig> raritiesSupplier,
    final @NotNull Supplier<Set<String>> activeModulesSupplier,
    final @NotNull Supplier<@Nullable TriggerEngine> triggerEngineSupplier,
    final @NotNull Function<UUID, CompletableFuture<ItemStack>> eggPackager
  ) {
    this(
      providers,
      profileLookup,
      catalogSupplier,
      raritiesSupplier,
      activeModulesSupplier,
      triggerEngineSupplier,
      eggPackager,
      PetEggCodec::readFromBukkitItem
    );
  }

  /**
   * Creates a public API facade with an explicit egg reader delegate for testing or custom item adapters.
   */
  public CoreDeltaPetsAPI(
    final @NotNull ProviderRegistry providers,
    final @NotNull Function<UUID, @Nullable PlayerPetProfile> profileLookup,
    final @NotNull Supplier<PetCatalogLoader.Catalog> catalogSupplier,
    final @NotNull Supplier<RaritiesConfig> raritiesSupplier,
    final @NotNull Supplier<Set<String>> activeModulesSupplier,
    final @NotNull Supplier<@Nullable TriggerEngine> triggerEngineSupplier,
    final @NotNull Function<UUID, CompletableFuture<ItemStack>> eggPackager,
    final @NotNull BiFunction<ItemStack, Set<String>, @Nullable SerializedPetData> eggReader
  ) {
    this.providers = Objects.requireNonNull(providers, "providers");
    this.profileLookup = Objects.requireNonNull(profileLookup, "profileLookup");
    this.catalogSupplier = Objects.requireNonNull(catalogSupplier, "catalogSupplier");
    this.raritiesSupplier = Objects.requireNonNull(raritiesSupplier, "raritiesSupplier");
    this.activeModulesSupplier = Objects.requireNonNull(activeModulesSupplier, "activeModulesSupplier");
    this.triggerEngineSupplier = Objects.requireNonNull(triggerEngineSupplier, "triggerEngineSupplier");
    this.eggPackager = Objects.requireNonNull(eggPackager, "eggPackager");
    this.eggReader = Objects.requireNonNull(eggReader, "eggReader");
  }

  @Override
  public @Nullable PlayerPetProfile profile(final @NotNull UUID playerUuid) {
    Objects.requireNonNull(playerUuid, "playerUuid");
    return profileLookup.apply(playerUuid);
  }

  @Override
  public @NotNull @UnmodifiableView List<ActivePet> activePets(final @NotNull UUID playerUuid) {
    Objects.requireNonNull(playerUuid, "playerUuid");
    final PlayerPetProfile profile = profileLookup.apply(playerUuid);
    return profile == null ? List.of() : profile.activePets();
  }

  @Override
  public @Nullable PetSpecies species(final @NotNull String speciesId) {
    Objects.requireNonNull(speciesId, "speciesId");
    return catalogSupplier.get().find(speciesId);
  }

  @Override
  public @NotNull @UnmodifiableView Collection<PetSpecies> allSpecies() {
    return catalogSupplier.get().allSpecies();
  }

  @Override
  public @Nullable PetRarity rarity(final @NotNull String rarityId) {
    Objects.requireNonNull(rarityId, "rarityId");
    return raritiesSupplier.get().find(rarityId);
  }

  @Override
  public @NotNull @UnmodifiableView Set<String> activeModules() {
    return activeModulesSupplier.get();
  }

  @Override
  public boolean isModuleEnabled(final @NotNull String moduleId) {
    Objects.requireNonNull(moduleId, "moduleId");
    return activeModulesSupplier.get().contains(moduleId);
  }

  @Override
  public @NotNull CompletableFuture<ItemStack> packagePetToEgg(final @NotNull UUID petUuid) {
    Objects.requireNonNull(petUuid, "petUuid");
    return eggPackager.apply(petUuid);
  }

  @Override
  public @Nullable SerializedPetData readPetEgg(final @NotNull ItemStack item) {
    Objects.requireNonNull(item, "item");
    return eggReader.apply(item, activeModulesSupplier.get());
  }

  @Override
  public double combinedMultiplier(final @NotNull UUID playerUuid, final @NotNull BoostType type) {
    return providers.combinedMultiplier(playerUuid, type);
  }

  @Override
  public @Nullable TriggerEngine triggerEngine() {
    return triggerEngineSupplier.get();
  }

  @Override
  public void registerRenderer(final @NotNull String id, final @NotNull PetRendererFactory factory) {
    providers.registerRenderer(id, factory);
  }

  @Override
  public void registerPetAnimator(final @NotNull String id, final @NotNull PetAnimationProvider provider) {
    providers.registerPetAnimator(id, provider);
  }

  @Override
  public void registerPlayerAnimator(final @NotNull String id, final @NotNull PlayerAnimationProvider provider) {
    providers.registerPlayerAnimator(id, provider);
  }

  @Override
  public void registerXpSource(final @NotNull String id, final @NotNull XpSourceAdapter adapter) {
    providers.registerXpSource(id, adapter);
  }

  @Override
  public void registerCurrency(final @NotNull String id, final @NotNull CurrencyProvider provider) {
    providers.registerCurrency(id, provider);
  }

  @Override
  public void registerProtection(final @NotNull String id, final @NotNull ProtectionProvider provider) {
    providers.registerProtection(id, provider);
  }

  @Override
  public void registerBoostProvider(final @NotNull String id, final @NotNull BoostProvider provider) {
    providers.registerBoostProvider(id, provider);
  }

  @Override
  public void registerPlaceholderProvider(final @NotNull String id, final @NotNull PetPlaceholderProvider provider) {
    providers.registerPlaceholderProvider(id, provider);
  }

  /**
   * Returns a module-scoped {@link DeltaPetsAPI} view attributing registered providers to {@code moduleId}.
   */
  public @NotNull DeltaPetsAPI scopedToModule(
    final @NotNull String moduleId,
    final @NotNull Runnable activeGuard
  ) {
    Objects.requireNonNull(moduleId, "moduleId");
    Objects.requireNonNull(activeGuard, "activeGuard");
    if (moduleId.isBlank()) throw new IllegalArgumentException("moduleId must not be blank");
    return new ScopedModuleDeltaPetsAPI(moduleId, activeGuard);
  }

  @Override
  public void registerCustomItemResolver(final @NotNull String id, final @NotNull CustomItemResolver resolver) {
    providers.registerCustomItemResolver(id, resolver);
  }

  private final class ScopedModuleDeltaPetsAPI implements DeltaPetsAPI {

    private final String moduleId;
    private final Runnable activeGuard;

    private ScopedModuleDeltaPetsAPI(final String moduleId, final Runnable activeGuard) {
      this.moduleId = moduleId;
      this.activeGuard = activeGuard;
    }

    @Override
    public @Nullable PlayerPetProfile profile(final @NotNull UUID playerUuid) {
      return CoreDeltaPetsAPI.this.profile(playerUuid);
    }

    @Override
    public @NotNull @UnmodifiableView List<ActivePet> activePets(final @NotNull UUID playerUuid) {
      return CoreDeltaPetsAPI.this.activePets(playerUuid);
    }

    @Override
    public @Nullable PetSpecies species(final @NotNull String speciesId) {
      return CoreDeltaPetsAPI.this.species(speciesId);
    }

    @Override
    public @NotNull @UnmodifiableView Collection<PetSpecies> allSpecies() {
      return CoreDeltaPetsAPI.this.allSpecies();
    }

    @Override
    public @Nullable PetRarity rarity(final @NotNull String rarityId) {
      return CoreDeltaPetsAPI.this.rarity(rarityId);
    }

    @Override
    public @NotNull @UnmodifiableView Set<String> activeModules() {
      return CoreDeltaPetsAPI.this.activeModules();
    }

    @Override
    public boolean isModuleEnabled(final @NotNull String moduleId) {
      return CoreDeltaPetsAPI.this.isModuleEnabled(moduleId);
    }

    @Override
    public @NotNull CompletableFuture<ItemStack> packagePetToEgg(final @NotNull UUID petUuid) {
      return CoreDeltaPetsAPI.this.packagePetToEgg(petUuid);
    }

    @Override
    public @Nullable SerializedPetData readPetEgg(final @NotNull ItemStack item) {
      return CoreDeltaPetsAPI.this.readPetEgg(item);
    }

    @Override
    public double combinedMultiplier(final @NotNull UUID playerUuid, final @NotNull BoostType type) {
      return CoreDeltaPetsAPI.this.combinedMultiplier(playerUuid, type);
    }

    @Override
    public @Nullable TriggerEngine triggerEngine() {
      return CoreDeltaPetsAPI.this.triggerEngine();
    }

    @Override
    public void registerRenderer(final @NotNull String id, final @NotNull PetRendererFactory factory) {
      activeGuard.run();
      providers.registerRenderer(moduleId, id, factory);
    }

    @Override
    public void registerPetAnimator(final @NotNull String id, final @NotNull PetAnimationProvider provider) {
      activeGuard.run();
      providers.registerPetAnimator(moduleId, id, provider);
    }

    @Override
    public void registerPlayerAnimator(final @NotNull String id, final @NotNull PlayerAnimationProvider provider) {
      activeGuard.run();
      providers.registerPlayerAnimator(moduleId, id, provider);
    }

    @Override
    public void registerXpSource(final @NotNull String id, final @NotNull XpSourceAdapter adapter) {
      activeGuard.run();
      providers.registerXpSource(moduleId, id, adapter);
    }

    @Override
    public void registerCurrency(final @NotNull String id, final @NotNull CurrencyProvider provider) {
      activeGuard.run();
      providers.registerCurrency(moduleId, id, provider);
    }

    @Override
    public void registerProtection(final @NotNull String id, final @NotNull ProtectionProvider provider) {
      activeGuard.run();
      providers.registerProtection(moduleId, id, provider);
    }

    @Override
    public void registerBoostProvider(final @NotNull String id, final @NotNull BoostProvider provider) {
      activeGuard.run();
      providers.registerBoostProvider(moduleId, id, provider);
    }

    @Override
    public void registerPlaceholderProvider(final @NotNull String id, final @NotNull PetPlaceholderProvider provider) {
      activeGuard.run();
      providers.registerPlaceholderProvider(moduleId, id, provider);
    }

    @Override
    public void registerCustomItemResolver(final @NotNull String id, final @NotNull CustomItemResolver resolver) {
      activeGuard.run();
      providers.registerCustomItemResolver(moduleId, id, resolver);
    }
  }
}
