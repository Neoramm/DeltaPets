package io.github.neoramm.deltapets.core.trigger;

import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.trigger.PetKeys;
import io.github.neoramm.deltapets.api.trigger.PetTriggerTypes;
import io.github.neoramm.deltapets.core.config.ModulesConfig;
import io.github.neoramm.deltapets.core.config.PetCatalogLoader;
import io.github.neoramm.deltapets.core.module.ModuleServiceRegistry;
import io.github.neoramm.deltapets.core.scheduler.CoreSchedulerAdapter;
import io.github.neoramm.triggerengine.core.api.ContextKey;
import io.github.neoramm.triggerengine.core.api.NumberKey;
import io.github.neoramm.triggerengine.core.api.TriggerHolder;
import io.github.neoramm.triggerengine.core.compile.CompileResult;
import io.github.neoramm.triggerengine.core.compile.LoadSession;
import io.github.neoramm.triggerengine.core.config.ConfigNode;
import io.github.neoramm.triggerengine.core.config.NodeKind;
import io.github.neoramm.triggerengine.core.runtime.TriggerContext;
import io.github.neoramm.triggerengine.core.runtime.TriggerEngine;
import io.github.neoramm.triggerengine.core.runtime.impl.DefaultTriggerEngine;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.UUID;

/**
 * Conditional reactive trigger-engine bootstrap supporting standalone Paper, shared MetaCore, and pure-engine tests.
 */
public final class ReactiveEngineBootstrap {

    private static final String DELTAPETS_UNIT = "deltapets";

    private final EngineHost host;
    private final TriggerEngine engine;
    private final CorePetKeys petKeys;
    private final CorePetTriggerTypes petTriggerTypes;
    private final PetTriggerDispatcher dispatcher;
    private final @Nullable ModuleServiceRegistry services;
    private volatile @Nullable PetCatalogLoader.Catalog stagedCatalog;

    private ReactiveEngineBootstrap(
            final EngineHost host,
            final @Nullable ModuleServiceRegistry services
    ) {
        this.host = host;
        this.engine = host.engine();
        this.services = services;
        this.petKeys = CorePetKeys.register(engine.keys());
        this.petTriggerTypes = CorePetTriggerTypes.register(engine.types(), engine.keys(), petKeys);
        PetPropertyRegistrar.registerAll(engine.properties(), services);
        this.dispatcher = new PetTriggerDispatcher(engine, petKeys, services);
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
            }
        };
        return new ReactiveEngineBootstrap(directHost, services);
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
        if (MetaCoreHost.isAvailable()) {
            final HolderRef holderRef = new HolderRef();
            final EngineHost sharedHost = MetaCoreHost.createShared(
                    DELTAPETS_UNIT,
                    schedulerAdapter,
                    session -> {
                        final ReactiveEngineBootstrap bootstrap = holderRef.bootstrap;
                        if (bootstrap != null) bootstrap.populateSession(session, bootstrap.stagedCatalog);
                        return () -> {
                        };
                    }
            );
            final ReactiveEngineBootstrap bootstrap = new ReactiveEngineBootstrap(sharedHost, services);
            holderRef.bootstrap = bootstrap;
            return bootstrap;
        }
        final EngineHost standaloneHost = PaperReactiveHost.createStandalone(plugin, schedulerAdapter);
        return new ReactiveEngineBootstrap(standaloneHost, services);
    }

    /**
     * Starts the underlying trigger runtime host if required by standalone or MetaCore integration mode.
     */
    public void start() {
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
            final PetTriggerHolder holder = new PetTriggerHolder(entry.species().id(), petKeys);
            session.add(triggers, placeholders, holder);
        }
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

    private static final class HolderRef {
        private volatile @Nullable ReactiveEngineBootstrap bootstrap;
    }

    private static final class PetTriggerHolder implements TriggerHolder {

        private final String speciesId;
        private final PetKeys petKeys;

        private PetTriggerHolder(final String speciesId, final PetKeys petKeys) {
            this.speciesId = speciesId;
            this.petKeys = petKeys;
        }

        @Override
        public @NotNull String id() {
            return speciesId;
        }

        @Override
        public boolean bind(final @NotNull TriggerContext ctx) {
            final ActivePet pet = ctx.get(petKeys.pet());
            return pet != null && speciesId.equals(pet.species().id());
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
