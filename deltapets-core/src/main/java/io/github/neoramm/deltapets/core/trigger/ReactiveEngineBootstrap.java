package io.github.neoramm.deltapets.core.trigger;

import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.PlayerPetProfile;
import io.github.neoramm.deltapets.api.trigger.PetKeys;
import io.github.neoramm.deltapets.api.trigger.PetSlotScan;
import io.github.neoramm.deltapets.api.trigger.PetTriggerTypes;
import io.github.neoramm.deltapets.core.config.ModulesConfig;
import io.github.neoramm.deltapets.core.config.PetCatalogLoader;
import io.github.neoramm.deltapets.core.config.RaritiesConfig;
import io.github.neoramm.deltapets.core.module.ModuleServiceRegistry;
import io.github.neoramm.deltapets.core.scheduler.CoreSchedulerAdapter;
import io.github.neoramm.triggerengine.core.api.ContextKey;
import io.github.neoramm.triggerengine.core.api.NumberKey;
import io.github.neoramm.triggerengine.core.api.TriggerHolder;
import io.github.neoramm.triggerengine.core.api.TriggerType;
import io.github.neoramm.triggerengine.core.compile.CompileResult;
import io.github.neoramm.triggerengine.core.compile.LoadSession;
import io.github.neoramm.triggerengine.core.config.ConfigNode;
import io.github.neoramm.triggerengine.core.config.NodeKind;
import io.github.neoramm.triggerengine.core.runtime.TriggerContext;
import io.github.neoramm.triggerengine.core.runtime.TriggerEngine;
import io.github.neoramm.triggerengine.core.runtime.impl.DefaultTriggerEngine;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Conditional reactive trigger-engine bootstrap supporting standalone Paper, shared MetaCore, and pure-engine tests.
 */
public final class ReactiveEngineBootstrap {

  private static final String DELTAPETS_UNIT = "deltapets";
  private static final Map<TriggerEngine, SharedRegistration> ENGINE_REGISTRATIONS =
    Collections.synchronizedMap(new WeakHashMap<>());

  private final EngineHost host;
  private final TriggerEngine engine;
  private final CorePetKeys petKeys;
  private final CorePetTriggerTypes petTriggerTypes;
  private final PetTriggerDispatcher dispatcher;
  private final @Nullable ModuleServiceRegistry services;
  private final @Nullable ContextKey<?> playerKey;
  private final AtomicBoolean sessionLoadedSinceStart = new AtomicBoolean();
  private volatile @Nullable PetCatalogLoader.Catalog stagedCatalog;
  private volatile @Nullable Function<UUID, @Nullable PlayerPetProfile> profileLookup;
  private volatile @Nullable Supplier<RaritiesConfig> raritiesSupplier;
  private volatile Function<UUID, @Nullable Player> playerLookup;

  private ReactiveEngineBootstrap(
    final EngineHost host,
    final @Nullable ModuleServiceRegistry services,
    final Function<UUID, @Nullable Player> playerLookup
  ) {
    this.host = host;
    this.engine = host.engine();
    this.services = services;
    this.playerLookup = Objects.requireNonNull(playerLookup, "playerLookup");
    final SharedRegistration registration = ensureRegistered(engine, services);
    this.petKeys = registration.petKeys();
    this.petTriggerTypes = registration.petTriggerTypes();
    this.playerKey = engine.keys().findRef("player");
    this.dispatcher = new PetTriggerDispatcher(engine, petKeys, services, null, playerLookup);
  }

  /**
   * Pre-registers core pet keys, trigger types, and properties on a shared {@code MetaCore} engine before freeze.
   */
  public static void prepareSharedMetaCoreIfAvailable() {
    final TriggerEngine sharedEngine = MetaCoreHost.sharedEngineIfAvailable();
    if (sharedEngine == null) return;
    synchronized (ENGINE_REGISTRATIONS) {
      if (ENGINE_REGISTRATIONS.containsKey(sharedEngine) || sharedEngine.keys().isFrozen()) return;
      ensureRegistered(sharedEngine, null);
    }
  }

  private static SharedRegistration ensureRegistered(
    final TriggerEngine engine,
    final @Nullable ModuleServiceRegistry services
  ) {
    final SharedRegistration registration;
    synchronized (ENGINE_REGISTRATIONS) {
      SharedRegistration existing = ENGINE_REGISTRATIONS.get(engine);
      if (existing == null) {
        final CorePetKeys keys = CorePetKeys.register(engine.keys());
        final CorePetTriggerTypes types = CorePetTriggerTypes.register(engine.types(), engine.keys(), keys);
        existing = new SharedRegistration(keys, types);
        ENGINE_REGISTRATIONS.put(engine, existing);
      }
      registration = existing;
    }
    PetPropertyRegistrar.registerAll(engine.properties(), services);
    return registration;
  }

  /**
   * Checks whether any enabled module or loaded pet catalog block requires initializing {@code trigger-engine}.
   */
  public static boolean isRequired(
    final @NotNull ModulesConfig modules,
    final @Nullable PetCatalogLoader.Catalog catalog
  ) {
    Objects.requireNonNull(modules, "modules");
    if (modules.hasAnyReactiveModule()) return true;
    if (catalog == null) return false;
    for (final PetCatalogLoader.LoadedPet entry : catalog.entries()) {
      if (hasContent(entry.triggersNode()) || hasContent(entry.placeholdersNode())) return true;
    }
    return false;
  }

  /**
   * Bootstraps reactive triggers against a pre-built {@link TriggerEngine} before its first {@code beginLoad()}.
   */
  public static @NotNull ReactiveEngineBootstrap forEngine(
    final @NotNull TriggerEngine engine,
    final @Nullable ModuleServiceRegistry services
  ) {
    Objects.requireNonNull(engine, "engine");
    final EngineHost directHost = new EngineHost() {
      @Override
      public TriggerEngine engine() {
        return engine;
      }

      @Override
      public boolean isShared() {
        return false;
      }

      @Override
      public void start() {
      }

      @Override
      public void shutdown() {
        if (engine instanceof final DefaultTriggerEngine defaultEngine) defaultEngine.unload(DELTAPETS_UNIT);
      }
    };
    return new ReactiveEngineBootstrap(directHost, services, PetTriggerDispatcher.defaultPlayerLookup());
  }

  /**
   * Bootstraps reactive triggers in shared {@code MetaCore} mode when present, or standalone {@code PaperTriggers}.
   */
  public static @NotNull ReactiveEngineBootstrap createPlatform(
    final @NotNull Plugin plugin,
    final @Nullable CoreSchedulerAdapter schedulerAdapter,
    final @Nullable ModuleServiceRegistry services
  ) {
    Objects.requireNonNull(plugin, "plugin");
    final Function<UUID, @Nullable Player> pluginPlayerLookup = uuid -> plugin.getServer().getPlayer(uuid);
    if (MetaCoreHost.isAvailable()) {
      final HolderRef holderRef = new HolderRef();
      final EngineHost sharedHost = MetaCoreHost.createShared(
        DELTAPETS_UNIT,
        schedulerAdapter,
        session -> {
          final ReactiveEngineBootstrap bootstrap = holderRef.bootstrap;
          if (bootstrap != null) {
            bootstrap.sessionLoadedSinceStart.set(true);
            bootstrap.populateSession(session, bootstrap.stagedCatalog);
          }
          return () -> {
          };
        }
      );
      final ReactiveEngineBootstrap bootstrap = new ReactiveEngineBootstrap(
        sharedHost,
        services,
        pluginPlayerLookup
      );
      holderRef.bootstrap = bootstrap;
      return bootstrap;
    }
    final EngineHost standaloneHost = PaperReactiveHost.createStandalone(plugin, schedulerAdapter);
    return new ReactiveEngineBootstrap(standaloneHost, services, pluginPlayerLookup);
  }

  /**
   * Attaches runtime profile, rarity, and player lookups used when binding native Paper and pet events.
   */
  public void bindRuntime(
    final @Nullable Function<UUID, @Nullable PlayerPetProfile> profileLookup,
    final @Nullable Supplier<RaritiesConfig> raritiesSupplier,
    final @Nullable Function<UUID, @Nullable Player> playerLookup
  ) {
    if (profileLookup != null) this.profileLookup = profileLookup;
    if (raritiesSupplier != null) this.raritiesSupplier = raritiesSupplier;
    if (playerLookup != null) this.playerLookup = playerLookup;
    this.dispatcher.updateLookups(raritiesSupplier, playerLookup);
  }

  /**
   * Stages {@code catalog} for deferred compilation by shared hosts before invoking {@link #start()}.
   */
  public void stageCatalog(final @NotNull PetCatalogLoader.Catalog catalog) {
    this.stagedCatalog = Objects.requireNonNull(catalog, "catalog");
  }

  /**
   * Indicates whether a shared host already invoked the session loader during {@link #start()}.
   */
  public boolean wasSessionLoadedSinceStart() {
    return sessionLoadedSinceStart.get();
  }

  /**
   * Starts the underlying trigger runtime host if required by standalone or MetaCore integration mode.
   */
  public void start() {
    sessionLoadedSinceStart.set(false);
    host.start();
  }

  /**
   * Rebinds optional progression and combat views onto the expression property registry after modules enable.
   */
  public void refreshOptionalProperties() {
    if (services != null) PetPropertyRegistrar.bindOptionalViews(engine.properties(), services);
  }

  /**
   * Compiles active pet trigger and placeholder sections atomically via {@code beginLoad("deltapets")}.
   */
  public @NotNull CompileResult compileCatalog(final @NotNull PetCatalogLoader.Catalog catalog) {
    Objects.requireNonNull(catalog, "catalog");
    this.stagedCatalog = catalog;
    final LoadSession session = engine instanceof final DefaultTriggerEngine defaultEngine
      ? defaultEngine.beginLoad(DELTAPETS_UNIT)
      : engine.beginLoad();
    populateSession(session, catalog);
    return session.commit();
  }

  /**
   * Clears per-player reactive cooldown entries when running in standalone non-shared mode.
   */
  public void onPlayerQuit(final @NotNull UUID playerUuid) {
    Objects.requireNonNull(playerUuid, "playerUuid");
    if (!host.isShared()) engine.cooldowns().clear(playerUuid);
  }

  /**
   * Shuts down standalone trigger services or unregisters the shared {@code MetaCore} module.
   */
  public void shutdown() {
    PetPropertyRegistrar.unbindOptionalViews(engine.properties());
    host.shutdown();
  }

  /**
   * Returns the underlying reactive trigger engine instance.
   */
  public @NotNull TriggerEngine engine() {
    return engine;
  }

  /**
   * Returns the registered pet trigger context, numeric, and scratch keys.
   */
  public @NotNull PetKeys petKeys() {
    return petKeys;
  }

  /**
   * Returns the registered pet trigger types.
   */
  public @NotNull PetTriggerTypes petTriggerTypes() {
    return petTriggerTypes;
  }

  /**
   * Returns the guarded event dispatcher bound to this reactive engine.
   */
  public @NotNull PetTriggerDispatcher dispatcher() {
    return dispatcher;
  }

  /**
   * Indicates whether the engine runs inside a shared {@code MetaCore} runtime.
   */
  public boolean isSharedMode() {
    return host.isShared();
  }

  private void populateSession(final LoadSession session, final @Nullable PetCatalogLoader.Catalog catalog) {
    if (catalog == null) return;
    for (final PetCatalogLoader.LoadedPet entry : catalog.entries()) {
      final ConfigNode triggers = hasContent(entry.triggersNode()) ? entry.triggersNode() : null;
      final ConfigNode placeholders = hasContent(entry.placeholdersNode()) ? entry.placeholdersNode() : null;
      if (triggers == null && placeholders == null) continue;
      final PetTriggerHolder holder = new PetTriggerHolder(entry.species().id());
      session.add(triggers, placeholders, holder);
    }
  }

  private static @Nullable UUID extractPlayerUuid(final @Nullable Object rawPlayer) {
    if (rawPlayer == null) return null;
    if (rawPlayer instanceof final UUID uuid) return uuid;
    if (rawPlayer instanceof final Entity entity) return entity.getUniqueId();
    if (rawPlayer instanceof final OfflinePlayer offline) return offline.getUniqueId();
    return null;
  }

  private static boolean hasContent(final @Nullable ConfigNode node) {
    if (node == null || node.kind() == NodeKind.EMPTY) return false;
    if (node.kind() == NodeKind.MAP) return !node.keys().isEmpty();
    if (node.kind() == NodeKind.LIST) return !node.elements().isEmpty();
    return true;
  }

  interface EngineHost {
    TriggerEngine engine();

    boolean isShared();

    void start();

    void shutdown();
  }

  private record SharedRegistration(CorePetKeys petKeys, CorePetTriggerTypes petTriggerTypes) {
  }

  private static final class HolderRef {
    private volatile @Nullable ReactiveEngineBootstrap bootstrap;
  }

  private final class PetTriggerHolder implements TriggerHolder {

    private final String speciesId;

    private PetTriggerHolder(final String speciesId) {
      this.speciesId = speciesId;
    }

    @Override
    public @NotNull String id() {
      return speciesId;
    }

    @Override
    public boolean bind(final @NotNull TriggerContext ctx) {
      final TriggerType type = ctx.type();
      if (type != null && type.provides(petKeys.pet())) {
        final ActivePet pet = ctx.get(petKeys.pet());
        if (pet == null || !speciesId.equals(pet.species().id())) return false;
        fillMissingPetEventKeys(ctx, pet);
        return true;
      }

      final Function<UUID, @Nullable PlayerPetProfile> profiles = profileLookup;
      if (playerKey != null && profiles != null) {
        final UUID playerUuid = extractPlayerUuid(ctx.get(playerKey));
        if (playerUuid == null) return clearUnboundPet(ctx);
        final PlayerPetProfile profile = profiles.apply(playerUuid);
        if (profile == null) return clearUnboundPet(ctx);
        final List<ActivePet> activePets = profile.activePets();
        if (activePets.isEmpty()) return clearUnboundPet(ctx);

        final PetSlotScan scan = ctx.scratch(petKeys.slotScan());
        scan.reset();
        ActivePet matched = null;
        for (int i = 0, count = activePets.size(); i < count; i++) {
          final ActivePet candidate = activePets.get(i);
          if (speciesId.equals(candidate.species().id())) {
            scan.add(candidate);
            if (matched == null) matched = candidate;
          }
        }
        if (matched == null) return clearUnboundPet(ctx);
        PetTriggerDispatcher.bindPetContext(
          ctx,
          petKeys,
          playerKey,
          matched,
          services,
          raritiesSupplier,
          playerLookup,
          true
        );
        return true;
      }

      final ActivePet pet = ctx.get(petKeys.pet());
      if (pet == null || !speciesId.equals(pet.species().id())) return false;
      fillMissingPetEventKeys(ctx, pet);
      return true;
    }

    private void fillMissingPetEventKeys(final TriggerContext ctx, final ActivePet pet) {
      if (ctx.get(petKeys.petSpecies()) == null) ctx.set(petKeys.petSpecies(), pet.species());
      if (playerKey != null && ctx.get(playerKey) == null) {
        PetTriggerDispatcher.bindOwnerPlayer(ctx, playerKey, pet.ownerUuid(), playerLookup);
      }
      if (ctx.getNumber(petKeys.petSlot()) == 0.0 && pet.activeSlot() != 0) {
        ctx.setNumber(petKeys.petSlot(), pet.activeSlot());
      }
    }

    private boolean clearUnboundPet(final TriggerContext ctx) {
      ctx.set(petKeys.pet(), null).set(petKeys.petSpecies(), null);
      return false;
    }

    @Override
    public boolean provides(final @NotNull ContextKey<?> key) {
      return key == petKeys.pet() || key == petKeys.petSpecies();
    }

    @Override
    public boolean provides(final @NotNull NumberKey key) {
      return key == petKeys.petLevel()
        || key == petKeys.petRarity()
        || key == petKeys.petGrade()
        || key == petKeys.petHappiness()
        || key == petKeys.petHunger()
        || key == petKeys.petSlot();
    }

    @Override
    public @Nullable Object placeholderInstance(final @NotNull TriggerContext ctx, final boolean create) {
      final ActivePet pet = ctx.get(petKeys.pet());
      return pet == null ? null : pet.uuid();
    }
  }
}
