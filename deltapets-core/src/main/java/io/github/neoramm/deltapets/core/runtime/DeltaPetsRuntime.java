package io.github.neoramm.deltapets.core.runtime;

import io.github.neoramm.deltapets.api.DeltaPetsAPI;
import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.PetSnapshot;
import io.github.neoramm.deltapets.api.model.PetSpecies;
import io.github.neoramm.deltapets.api.module.FeatureModule;
import io.github.neoramm.deltapets.api.scheduler.SchedulerAdapter;
import io.github.neoramm.deltapets.api.storage.SchemaMigration;
import io.github.neoramm.deltapets.api.storage.SerializedPetData;
import io.github.neoramm.deltapets.core.config.CoreConfig;
import io.github.neoramm.deltapets.core.config.LangManager;
import io.github.neoramm.deltapets.core.config.ModulesConfig;
import io.github.neoramm.deltapets.core.config.PetCatalogLoader;
import io.github.neoramm.deltapets.core.config.RaritiesConfig;
import io.github.neoramm.deltapets.core.config.SelectiveResourceExtractor;
import io.github.neoramm.deltapets.core.config.StorageConfigLoader;
import io.github.neoramm.deltapets.core.config.WorldsConfig;
import io.github.neoramm.deltapets.core.model.CoreActivePet;
import io.github.neoramm.deltapets.core.model.CorePlayerProfile;
import io.github.neoramm.deltapets.core.module.ModuleDescriptor;
import io.github.neoramm.deltapets.core.module.ModuleLifecycleManager;
import io.github.neoramm.deltapets.core.module.ModuleServiceRegistry;
import io.github.neoramm.deltapets.core.nbt.PetEggCodec;
import io.github.neoramm.deltapets.core.registry.ProviderRegistry;
import io.github.neoramm.deltapets.core.tick.PetTickPipeline;
import io.github.neoramm.deltapets.core.trigger.ReactiveEngineBootstrap;
import io.github.neoramm.deltapets.storage.spi.PlayerStorageRecord;
import io.github.neoramm.deltapets.storage.spi.SchemaMigrationPlan;
import io.github.neoramm.deltapets.storage.spi.SerializerRegistry;
import io.github.neoramm.deltapets.storage.spi.SessionLockService;
import io.github.neoramm.deltapets.storage.spi.StorageRepository;
import io.github.neoramm.deltapets.storage.spi.StorageSettings;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Deterministic lifecycle orchestrator coordinating configuration, storage, modules, triggers, ticks, and sessions.
 */
public final class DeltaPetsRuntime {

    private static final long SHUTDOWN_FLUSH_SECONDS = 5L;

    private final Path dataDirectory;
    private final Logger logger;
    private final SchedulerAdapter scheduler;
    private final Function<StorageSettings, StorageRepository> repositoryFactory;
    private final Function<StorageSettings, @Nullable SessionLockService> sessionLockFactory;
    private final @Nullable Function<String, @Nullable InputStream> resourceOpener;
    private final Function<ModuleServiceRegistry, @Nullable ReactiveEngineBootstrap> reactiveFactory;
    private final Function<SerializedPetData, ItemStack> eggItemFactory;
    private final int defaultMaxActiveSlots;

    private final ProviderRegistry providers = new ProviderRegistry();
    private final SerializerRegistry serializers = SerializerRegistry.create();
    private final ModuleServiceRegistry serviceRegistry = new ModuleServiceRegistry();
    private final PetTickPipeline tickPipeline;
    private final PetCatalogLoader catalogLoader = new PetCatalogLoader();
    private final LangManager langManager = new LangManager();
    private final Map<UUID, CorePlayerProfile> profiles = new ConcurrentHashMap<>();
    private final Map<UUID, Long> activeJoinEpochs = new ConcurrentHashMap<>();
    private final Set<UUID> packagingPets = ConcurrentHashMap.newKeySet();
    private final AtomicLong joinSequence = new AtomicLong();
    private final AtomicLong tickCounter = new AtomicLong();

    private final ModuleLifecycleManager moduleLifecycle;
    private final CoreDeltaPetsAPI api;

    private volatile ModulesConfig modulesConfig = ModulesConfig.defaults();
    private volatile CoreConfig coreConfig = CoreConfig.defaults();
    private volatile RaritiesConfig raritiesConfig = RaritiesConfig.defaults();
    private volatile WorldsConfig worldsConfig = WorldsConfig.defaults();
    private volatile PetCatalogLoader.Catalog petCatalog = PetCatalogLoader.Catalog.EMPTY;
    private volatile @Nullable StorageRepository storageRepository;
    private volatile @Nullable SessionLockService sessionLockService;
    private volatile @Nullable ReactiveEngineBootstrap reactiveBootstrap;
    private volatile boolean started;

    private DeltaPetsRuntime(final Builder builder) {
        this.dataDirectory = Objects.requireNonNull(builder.dataDirectory, "dataDirectory");
        this.logger = Objects.requireNonNull(builder.logger, "logger");
        this.scheduler = Objects.requireNonNull(builder.scheduler, "scheduler");
        this.repositoryFactory = Objects.requireNonNull(builder.repositoryFactory, "repositoryFactory");
        this.sessionLockFactory = Objects.requireNonNull(builder.sessionLockFactory, "sessionLockFactory");
        this.resourceOpener = builder.resourceOpener;
        this.reactiveFactory = Objects.requireNonNull(builder.reactiveFactory, "reactiveFactory");
        this.eggItemFactory = builder.eggItemFactory != null
                ? builder.eggItemFactory
                : data -> PetEggCodec.writeToBukkitItem(new ItemStack(Material.PLAYER_HEAD), data, serializers);
        this.defaultMaxActiveSlots = builder.defaultMaxActiveSlots;

        this.tickPipeline = new PetTickPipeline(() -> this.scheduler.runGlobalTimer(
                this::tickAllActivePets,
                1L,
                1L
        ));
        this.api = new CoreDeltaPetsAPI(
                providers,
                profiles::get,
                () -> petCatalog,
                () -> raritiesConfig,
                this::activeModuleIds,
                () -> reactiveBootstrap == null ? null : reactiveBootstrap.engine(),
                this::packagePetToEgg
        );
        this.moduleLifecycle = new ModuleLifecycleManager(
                api,
                dataDirectory,
                logger,
                scheduler,
                serializers,
                tickPipeline,
                serviceRegistry,
                this::clearModuleExtensionsAcrossRuntime,
                this::currentReactiveBindings
        );
    }

    /**
     * Creates a builder for configuring a {@link DeltaPetsRuntime} instance.
     */
    public static @NotNull Builder builder(
            final @NotNull Path dataDirectory,
            final @NotNull Logger logger,
            final @NotNull SchedulerAdapter scheduler,
            final @NotNull Function<StorageSettings, StorageRepository> repositoryFactory
    ) {
        return new Builder(dataDirectory, logger, scheduler, repositoryFactory);
    }

    /**
     * Registers a lazy module descriptor prior to runtime startup.
     */
    public void registerModule(final @NotNull ModuleDescriptor descriptor) {
        moduleLifecycle.register(descriptor);
    }

    /**
     * Executes deterministic startup: configs, storage migrations, selective catalog/lang, modules, and triggers.
     */
    public synchronized void start() {
        if (started) throw new IllegalStateException("DeltaPetsRuntime is already started");

        final ModulesConfig loadedModules = loadModulesConfig();
        this.modulesConfig = loadedModules;
        if (resourceOpener != null) {
            SelectiveResourceExtractor.extractDefaults(dataDirectory, loadedModules, resourceOpener);
        }

        this.coreConfig = loadCoreConfig();
        this.langManager.defaultLocale(coreConfig.defaultLanguage());
        this.raritiesConfig = loadRaritiesConfig();
        this.worldsConfig = loadWorldsConfig();

        final StorageSettings storageSettings = loadStorageSettings();
        final List<FeatureModule> preparedModules = moduleLifecycle.prepare(loadedModules);
        final List<SchemaMigration> migrations = moduleLifecycle.collectMigrations(preparedModules);
        final SchemaMigrationPlan migrationPlan = SchemaMigrationPlan.forActiveModules(
                migrations,
                loadedModules.enabledModules()
        );

        final StorageRepository repo = Objects.requireNonNull(
                repositoryFactory.apply(storageSettings),
                "repositoryFactory must not return null"
        );
        this.storageRepository = repo;
        this.sessionLockService = coreConfig.syncMode() == CoreConfig.SyncMode.NONE
                ? null
                : sessionLockFactory.apply(storageSettings);
        repo.initialize(migrationPlan.migrations()).join();

        this.petCatalog = catalogLoader.loadDirectory(dataDirectory.resolve("pets"), loadedModules);
        this.langManager.loadDirectory(dataDirectory.resolve("lang"), loadedModules);

        if (ReactiveEngineBootstrap.isRequired(loadedModules, petCatalog)) {
            final ReactiveEngineBootstrap bootstrap = reactiveFactory.apply(serviceRegistry);
            if (bootstrap != null) {
                this.reactiveBootstrap = bootstrap;
                bootstrap.start();
            }
        }

        try {
            moduleLifecycle.enablePrepared(preparedModules);
            final ReactiveEngineBootstrap bootstrap = this.reactiveBootstrap;
            if (bootstrap != null) {
                bootstrap.refreshOptionalProperties();
                bootstrap.compileCatalog(petCatalog);
            }
        } catch (final RuntimeException | Error failure) {
            if (this.reactiveBootstrap != null) {
                this.reactiveBootstrap.shutdown();
                this.reactiveBootstrap = null;
            }
            throw failure;
        }
        tickPipeline.recompile();
        this.started = true;
    }

    /**
     * Asynchronously awaits optional cross-server session lock release and loads a player's sparse profile.
     */
    public @NotNull CompletableFuture<CorePlayerProfile> onPlayerJoin(final @NotNull UUID playerUuid) {
        Objects.requireNonNull(playerUuid, "playerUuid");
        final StorageRepository repo = requireStartedRepository();
        final SessionLockService lockService = sessionLockService;
        final CoreConfig currentConfig = coreConfig;
        final long joinEpoch = joinSequence.incrementAndGet();
        activeJoinEpochs.put(playerUuid, joinEpoch);
        final AtomicBoolean lockAcquired = new AtomicBoolean();

        final CompletableFuture<Void> lockStep;
        if (lockService != null && currentConfig.syncMode() != CoreConfig.SyncMode.NONE) {
            lockStep = lockService.awaitUnlock(playerUuid, currentConfig.sessionLockAwaitTimeoutMillis())
                    .thenCompose(unlocked -> {
                        if (!isJoinStillActive(playerUuid, joinEpoch)) {
                            return CompletableFuture.failedFuture(
                                    new CancellationException("Player quit during join")
                            );
                        }
                        return lockService.acquireLock(
                                playerUuid,
                                currentConfig.serverId(),
                                currentConfig.sessionLockTtlMillis()
                        );
                    })
                    .thenAccept(acquired -> {
                        if (!acquired) {
                            throw new IllegalStateException("Failed to acquire session lock for " + playerUuid);
                        }
                        lockAcquired.set(true);
                    });
        } else {
            lockStep = CompletableFuture.completedFuture(null);
        }

        return lockStep.thenCompose(ignored -> {
                    if (!isJoinStillActive(playerUuid, joinEpoch)) {
                        return CompletableFuture.failedFuture(
                                new CancellationException("Player quit before profile load")
                        );
                    }
                    return repo.loadPlayer(playerUuid, moduleLifecycle.activeModules());
                })
                .thenCompose(record -> {
                    final CorePlayerProfile profile = record == null
                            ? new CorePlayerProfile(
                                    playerUuid,
                                    currentConfig.defaultLanguage(),
                                    false,
                                    false,
                                    defaultMaxActiveSlots
                            )
                            : CorePlayerProfile.fromStorageRecord(record, defaultMaxActiveSlots, serializers);
                    if (tryAttachJoinedProfile(playerUuid, joinEpoch, profile)) {
                        return CompletableFuture.completedFuture(profile);
                    }
                    return CompletableFuture.failedFuture(
                            new CancellationException("Player session ended during join")
                    );
                })
                .handle((profile, error) -> {
                    if (error == null) return CompletableFuture.completedFuture(profile);
                    if (lockAcquired.get()
                            && !activeJoinEpochs.containsKey(playerUuid)
                            && !profiles.containsKey(playerUuid)) {
                        return releaseLockIfPresent(playerUuid).handle((ignored, releaseError) -> {
                            final CompletableFuture<CorePlayerProfile> failed = new CompletableFuture<>();
                            failed.completeExceptionally(error);
                            return failed;
                        }).thenCompose(Function.identity());
                    }
                    return CompletableFuture.<CorePlayerProfile>failedFuture(error);
                })
                .thenCompose(Function.identity());
    }

    /**
     * Despawns active pets, saves sparse player state asynchronously, releases locks, and clears trigger cooldowns.
     */
    public @NotNull CompletableFuture<Void> onPlayerQuit(final @NotNull UUID playerUuid) {
        Objects.requireNonNull(playerUuid, "playerUuid");
        final ReactiveEngineBootstrap bootstrap = reactiveBootstrap;
        if (bootstrap != null) bootstrap.onPlayerQuit(playerUuid);

        final CorePlayerProfile[] removedRef = new CorePlayerProfile[1];
        activeJoinEpochs.compute(playerUuid, (ignoredKey, ignoredEpoch) -> {
            removedRef[0] = profiles.remove(playerUuid);
            return null;
        });
        final CorePlayerProfile profile = removedRef[0];
        final StorageRepository repo = storageRepository;
        if (profile == null || repo == null) return releaseLockIfPresent(playerUuid);

        profile.clearActivePets();
        final PlayerStorageRecord record = profile.toStorageRecord(serializers);
        return repo.savePlayer(record).thenCompose(ignored -> releaseLockIfPresent(playerUuid));
    }

    /**
     * Despawns any active pets on {@code playerUuid} whose required species permission is no longer granted.
     */
    public @NotNull List<ActivePet> onPermissionRevoked(
            final @NotNull UUID playerUuid,
            final @NotNull Predicate<String> permissionCheck
    ) {
        Objects.requireNonNull(playerUuid, "playerUuid");
        Objects.requireNonNull(permissionCheck, "permissionCheck");
        final CorePlayerProfile profile = profiles.get(playerUuid);
        if (profile == null) return List.of();

        final List<ActivePet> current = profile.activePets();
        if (current.isEmpty()) return List.of();
        List<ActivePet> despawned = null;
        for (int i = 0; i < current.size(); i++) {
            final ActivePet pet = current.get(i);
            final String permission = pet.species().permission();
            if (permission == null || permissionCheck.test(permission)) continue;
            final CoreActivePet removed = profile.despawnPet(pet.uuid());
            if (removed != null) {
                if (despawned == null) despawned = new ArrayList<>(2);
                despawned.add(removed);
            }
        }
        return despawned == null ? List.of() : List.copyOf(despawned);
    }

    /**
     * Hot-reloads module states against {@code newModulesConfig}, cleaning disabled extensions and recompiling ticks.
     */
    public synchronized void reloadModules(final @NotNull ModulesConfig newModulesConfig) {
        Objects.requireNonNull(newModulesConfig, "newModulesConfig");
        if (!started) throw new IllegalStateException("DeltaPetsRuntime is not started");

        if (resourceOpener != null) {
            SelectiveResourceExtractor.extractDefaults(dataDirectory, newModulesConfig, resourceOpener);
        }
        final PetCatalogLoader.Catalog nextCatalog = catalogLoader.loadDirectory(
                dataDirectory.resolve("pets"),
                newModulesConfig
        );
        final boolean reactiveNeeded = ReactiveEngineBootstrap.isRequired(newModulesConfig, nextCatalog);
        ReactiveEngineBootstrap createdBootstrap = null;
        if (reactiveNeeded && this.reactiveBootstrap == null) {
            createdBootstrap = reactiveFactory.apply(serviceRegistry);
            if (createdBootstrap != null) {
                this.reactiveBootstrap = createdBootstrap;
                createdBootstrap.start();
            }
        }

        try {
            moduleLifecycle.reload(newModulesConfig);
        } catch (final RuntimeException | Error failure) {
            if (createdBootstrap != null) {
                createdBootstrap.shutdown();
                this.reactiveBootstrap = null;
            }
            throw failure;
        }

        this.modulesConfig = newModulesConfig;
        this.petCatalog = nextCatalog;
        this.langManager.loadDirectory(dataDirectory.resolve("lang"), newModulesConfig);

        final ReactiveEngineBootstrap activeBootstrap = this.reactiveBootstrap;
        if (!reactiveNeeded && activeBootstrap != null) {
            activeBootstrap.shutdown();
            this.reactiveBootstrap = null;
        } else if (activeBootstrap != null) {
            activeBootstrap.refreshOptionalProperties();
            activeBootstrap.compileCatalog(nextCatalog);
        }
    }

    /**
     * Packages an active or owned pet into a tradeable egg item and persists the packaged status asynchronously.
     */
    public @NotNull CompletableFuture<ItemStack> packagePetToEgg(final @NotNull UUID petUuid) {
        Objects.requireNonNull(petUuid, "petUuid");
        final StorageRepository repo = requireStartedRepository();
        if (!packagingPets.add(petUuid)) {
            return CompletableFuture.failedFuture(
                    new IllegalStateException("Pet '" + petUuid + "' packaging is already in progress")
            );
        }
        try {
            for (final CorePlayerProfile profile : profiles.values()) {
                final CoreActivePet active = profile.findActivePet(petUuid);
                if (active != null) return packageActivePet(repo, profile, active);
                final PetSnapshot owned = profile.findOwnedPet(petUuid);
                if (owned != null) return packageOwnedPet(repo, profile, owned);
            }
            packagingPets.remove(petUuid);
            return CompletableFuture.failedFuture(new IllegalArgumentException("Unknown pet uuid: " + petUuid));
        } catch (final RuntimeException | Error failure) {
            packagingPets.remove(petUuid);
            return CompletableFuture.failedFuture(failure);
        }
    }

    private CompletableFuture<ItemStack> packageActivePet(
            final StorageRepository repo,
            final CorePlayerProfile profile,
            final CoreActivePet active
    ) {
        final UUID petUuid = active.uuid();
        if (active.isPackagedAsEgg()) {
            packagingPets.remove(petUuid);
            return CompletableFuture.failedFuture(
                    new IllegalStateException("Pet '" + petUuid + "' is already packaged as an egg")
            );
        }
        if (!active.species().isTradeable()) {
            packagingPets.remove(petUuid);
            return CompletableFuture.failedFuture(
                    new IllegalStateException("Pet species '" + active.species().id() + "' is not tradeable")
            );
        }
        final SerializedPetData packagedData = withPackagedFlag(active.toSerializedData(serializers));
        final ItemStack eggItem = Objects.requireNonNull(
                eggItemFactory.apply(packagedData),
                "eggItemFactory must not return null"
        );
        profile.despawnPet(petUuid);
        active.packagedAsEgg(true);
        profile.putOwnedPet(toSnapshot(packagedData));
        return repo.savePet(packagedData)
                .whenComplete((ignored, error) -> {
                    packagingPets.remove(petUuid);
                    if (error != null) {
                        active.packagedAsEgg(false);
                        profile.putOwnedPet(active.snapshot(serializers));
                    }
                })
                .thenApply(ignored -> eggItem);
    }

    private CompletableFuture<ItemStack> packageOwnedPet(
            final StorageRepository repo,
            final CorePlayerProfile profile,
            final PetSnapshot owned
    ) {
        final UUID petUuid = owned.uuid();
        if (owned.packagedAsEgg()) {
            packagingPets.remove(petUuid);
            return CompletableFuture.failedFuture(
                    new IllegalStateException("Pet '" + petUuid + "' is already packaged as an egg")
            );
        }
        final PetSpecies species = petCatalog.find(owned.speciesId());
        if (species != null && !species.isTradeable()) {
            packagingPets.remove(petUuid);
            return CompletableFuture.failedFuture(
                    new IllegalStateException("Pet species '" + species.id() + "' is not tradeable")
            );
        }
        final SerializedPetData packagedData = new SerializedPetData(
                owned.uuid(),
                owned.ownerUuid(),
                owned.speciesId(),
                owned.customName(),
                -1,
                owned.activeSkin(),
                true,
                owned.modulePayloads()
        );
        final ItemStack eggItem = Objects.requireNonNull(
                eggItemFactory.apply(packagedData),
                "eggItemFactory must not return null"
        );
        profile.putOwnedPet(toSnapshot(packagedData));
        return repo.savePet(packagedData)
                .whenComplete((ignored, error) -> {
                    packagingPets.remove(petUuid);
                    if (error != null) profile.putOwnedPet(owned);
                })
                .thenApply(ignored -> eggItem);
    }

    /**
     * Flushes cached player data, disables modules in reverse order, stops triggers, and shuts down storage.
     */
    public synchronized void shutdown() {
        if (!started) return;
        started = false;
        activeJoinEpochs.clear();
        packagingPets.clear();
        try {
            flushOnlineProfiles();
        } finally {
            moduleLifecycle.disableAll();
            tickPipeline.shutdown();
            if (reactiveBootstrap != null) {
                reactiveBootstrap.shutdown();
                reactiveBootstrap = null;
            }
            if (storageRepository != null) {
                awaitBounded(storageRepository.shutdown(), "storage shutdown");
                storageRepository = null;
            }
            sessionLockService = null;
            profiles.clear();
            providers.clear();
        }
    }

    /**
     * Returns the public {@link DeltaPetsAPI} implementation backed by this runtime.
     */
    public @NotNull DeltaPetsAPI api() {
        return api;
    }

    /**
     * Returns the compiled active pet tick pipeline managed by this runtime.
     */
    public @NotNull PetTickPipeline tickPipeline() {
        return tickPipeline;
    }

    /**
     * Returns the modular service registry shared across enabled modules.
     */
    public @NotNull ModuleServiceRegistry serviceRegistry() {
        return serviceRegistry;
    }

    /**
     * Returns the sparse module serializer registry managed for enabled modules.
     */
    public @NotNull SerializerRegistry serializerRegistry() {
        return serializers;
    }

    /**
     * Returns the selective multi-language message manager.
     */
    public @NotNull LangManager langManager() {
        return langManager;
    }

    /**
     * Returns the active per-world rules configuration.
     */
    public @NotNull WorldsConfig worldsConfig() {
        return worldsConfig;
    }

    /**
     * Returns the active core plugin configuration.
     */
    public @NotNull CoreConfig coreConfig() {
        return coreConfig;
    }

    /**
     * Returns the active module activation configuration.
     */
    public @NotNull ModulesConfig modulesConfig() {
        return modulesConfig;
    }

    /**
     * Returns the underlying scheduler adapter bound to this runtime.
     */
    public @NotNull SchedulerAdapter scheduler() {
        return scheduler;
    }

    /**
     * Returns the active reactive trigger bootstrap when enabled, or {@code null} when unused.
     */
    public @Nullable ReactiveEngineBootstrap reactiveBootstrap() {
        return reactiveBootstrap;
    }

    private Set<String> activeModuleIds() {
        return moduleLifecycle.activeModules();
    }

    private ModuleLifecycleManager.ReactiveBindings currentReactiveBindings() {
        final ReactiveEngineBootstrap bootstrap = reactiveBootstrap;
        if (bootstrap == null) return ModuleLifecycleManager.ReactiveBindings.NONE;
        return new ModuleLifecycleManager.ReactiveBindings(
                bootstrap.engine(),
                bootstrap.petKeys(),
                bootstrap.petTriggerTypes()
        );
    }

    private void tickAllActivePets() {
        if (tickPipeline.isEmpty()) return;
        final long currentTick = tickCounter.incrementAndGet();
        for (final CorePlayerProfile profile : profiles.values()) {
            tickPipeline.tickAll(profile.activePets(), currentTick);
        }
    }

    private void clearModuleExtensionsAcrossRuntime(final String moduleId) {
        for (final CorePlayerProfile profile : profiles.values()) profile.clearModuleExtensions(moduleId);
        for (final PetSpecies species : petCatalog.allSpecies()) species.clearModuleExtensions(moduleId);
    }

    private boolean isJoinStillActive(final UUID playerUuid, final long expectedEpoch) {
        return started && Long.valueOf(expectedEpoch).equals(activeJoinEpochs.get(playerUuid));
    }

    private boolean tryAttachJoinedProfile(
            final UUID playerUuid,
            final long expectedEpoch,
            final CorePlayerProfile profile
    ) {
        final boolean[] attached = new boolean[1];
        activeJoinEpochs.compute(playerUuid, (ignoredKey, currentEpoch) -> {
            if (started && currentEpoch != null && currentEpoch == expectedEpoch) {
                profiles.put(playerUuid, profile);
                attached[0] = true;
                return null;
            }
            return currentEpoch;
        });
        return attached[0];
    }

    private static SerializedPetData withPackagedFlag(final SerializedPetData preview) {
        return new SerializedPetData(
                preview.petUuid(),
                preview.ownerUuid(),
                preview.speciesId(),
                preview.customName(),
                -1,
                preview.activeSkin(),
                true,
                preview.modulePayloads()
        );
    }

    private static PetSnapshot toSnapshot(final SerializedPetData data) {
        return new PetSnapshot(
                data.petUuid(),
                data.ownerUuid(),
                data.speciesId(),
                data.customName(),
                data.activeSlot(),
                data.activeSkin(),
                data.packagedAsEgg(),
                data.modulePayloads()
        );
    }

    private CompletableFuture<Void> releaseLockIfPresent(final UUID playerUuid) {
        final SessionLockService lockService = sessionLockService;
        if (lockService == null || coreConfig.syncMode() == CoreConfig.SyncMode.NONE) {
            return CompletableFuture.completedFuture(null);
        }
        return lockService.releaseLock(playerUuid, coreConfig.serverId());
    }

    private void flushOnlineProfiles() {
        final StorageRepository repo = storageRepository;
        if (repo == null || profiles.isEmpty()) return;
        final List<CompletableFuture<Void>> pending = new ArrayList<>(profiles.size());
        for (final CorePlayerProfile profile : profiles.values()) {
            profile.clearActivePets();
            final PlayerStorageRecord record = profile.toStorageRecord(serializers);
            final UUID playerUuid = profile.playerUuid();
            pending.add(repo.savePlayer(record).thenCompose(ignored -> releaseLockIfPresent(playerUuid)));
        }
        awaitBounded(CompletableFuture.allOf(pending.toArray(new CompletableFuture<?>[0])), "profile flush");
    }

    private void awaitBounded(final CompletableFuture<Void> future, final String operation) {
        try {
            future.get(SHUTDOWN_FLUSH_SECONDS, TimeUnit.SECONDS);
        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.warn("Interrupted during {}", operation, e);
        } catch (final ExecutionException | TimeoutException e) {
            logger.error("Failed to complete {} within {}s", operation, SHUTDOWN_FLUSH_SECONDS, e);
        }
    }

    private StorageRepository requireStartedRepository() {
        final StorageRepository repo = storageRepository;
        if (!started || repo == null) throw new IllegalStateException("DeltaPetsRuntime is not started");
        return repo;
    }

    private ModulesConfig loadModulesConfig() {
        final Path file = dataDirectory.resolve("modules.yml");
        return Files.exists(file) ? ModulesConfig.load(file) : ModulesConfig.defaults();
    }

    private CoreConfig loadCoreConfig() {
        final Path file = dataDirectory.resolve("config.yml");
        return Files.exists(file) ? CoreConfig.load(file) : CoreConfig.defaults();
    }

    private RaritiesConfig loadRaritiesConfig() {
        final Path file = dataDirectory.resolve("rarities.yml");
        return Files.exists(file) ? RaritiesConfig.load(file) : RaritiesConfig.defaults();
    }

    private WorldsConfig loadWorldsConfig() {
        final Path file = dataDirectory.resolve("worlds.yml");
        return Files.exists(file) ? WorldsConfig.load(file) : WorldsConfig.defaults();
    }

    private StorageSettings loadStorageSettings() {
        final Path file = dataDirectory.resolve("database.yml");
        if (Files.exists(file)) return StorageConfigLoader.load(file, dataDirectory);
        return StorageConfigLoader.parse("type: sqlite\nfile: deltapets.db\n", dataDirectory);
    }

    /**
     * Fluent builder constructing a configured {@link DeltaPetsRuntime}.
     */
    public static final class Builder {

        private final Path dataDirectory;
        private final Logger logger;
        private final SchedulerAdapter scheduler;
        private final Function<StorageSettings, StorageRepository> repositoryFactory;
        private Function<StorageSettings, @Nullable SessionLockService> sessionLockFactory = ignored -> null;
        private @Nullable Function<String, @Nullable InputStream> resourceOpener;
        private Function<ModuleServiceRegistry, @Nullable ReactiveEngineBootstrap> reactiveFactory = ignored -> null;
        private @Nullable Function<SerializedPetData, ItemStack> eggItemFactory;
        private int defaultMaxActiveSlots = 1;

        private Builder(
                final Path dataDirectory,
                final Logger logger,
                final SchedulerAdapter scheduler,
                final Function<StorageSettings, StorageRepository> repositoryFactory
        ) {
            this.dataDirectory = Objects.requireNonNull(dataDirectory, "dataDirectory");
            this.logger = Objects.requireNonNull(logger, "logger");
            this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
            this.repositoryFactory = Objects.requireNonNull(repositoryFactory, "repositoryFactory");
        }

        /**
         * Configures an optional factory creating a {@link SessionLockService} for multi-server sync.
         */
        public @NotNull Builder sessionLockFactory(
                final @NotNull Function<StorageSettings, @Nullable SessionLockService> sessionLockFactory
        ) {
            this.sessionLockFactory = Objects.requireNonNull(sessionLockFactory, "sessionLockFactory");
            return this;
        }

        /**
         * Configures a classpath or bundle resource opener used for selective default file extraction.
         */
        public @NotNull Builder resourceOpener(
                final @Nullable Function<String, @Nullable InputStream> resourceOpener
        ) {
            this.resourceOpener = resourceOpener;
            return this;
        }

        /**
         * Configures the conditional reactive engine factory invoked only when triggers are needed.
         */
        public @NotNull Builder reactiveFactory(
                final @NotNull Function<ModuleServiceRegistry, @Nullable ReactiveEngineBootstrap> reactiveFactory
        ) {
            this.reactiveFactory = Objects.requireNonNull(reactiveFactory, "reactiveFactory");
            return this;
        }

        /**
         * Overrides the factory producing egg {@link ItemStack}s when packaging pets in tests or platforms.
         */
        public @NotNull Builder eggItemFactory(
                final @NotNull Function<SerializedPetData, ItemStack> eggItemFactory
        ) {
            this.eggItemFactory = Objects.requireNonNull(eggItemFactory, "eggItemFactory");
            return this;
        }

        /**
         * Sets the default maximum active summon slot capacity allocated for newly loaded player profiles.
         */
        public @NotNull Builder defaultMaxActiveSlots(final int defaultMaxActiveSlots) {
            if (defaultMaxActiveSlots < 1) throw new IllegalArgumentException("defaultMaxActiveSlots must be >= 1");
            this.defaultMaxActiveSlots = defaultMaxActiveSlots;
            return this;
        }

        /**
         * Builds the configured {@link DeltaPetsRuntime} instance.
         */
        public @NotNull DeltaPetsRuntime build() {
            return new DeltaPetsRuntime(this);
        }
    }
}
