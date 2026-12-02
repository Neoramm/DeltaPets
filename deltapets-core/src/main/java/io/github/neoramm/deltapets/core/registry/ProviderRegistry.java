package io.github.neoramm.deltapets.core.registry;

import io.github.neoramm.deltapets.api.animation.PetAnimationProvider;
import io.github.neoramm.deltapets.api.animation.PlayerAnimationProvider;
import io.github.neoramm.deltapets.api.boost.BoostProvider;
import io.github.neoramm.deltapets.api.boost.BoostType;
import io.github.neoramm.deltapets.api.economy.CurrencyProvider;
import io.github.neoramm.deltapets.api.integration.CustomItemResolver;
import io.github.neoramm.deltapets.api.integration.PetPlaceholderProvider;
import io.github.neoramm.deltapets.api.model.PetRenderBackend;
import io.github.neoramm.deltapets.api.progression.XpSourceAdapter;
import io.github.neoramm.deltapets.api.protection.ProtectionProvider;
import io.github.neoramm.deltapets.api.render.PetRendererFactory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnmodifiableView;

import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Thread-safe adapter registry maintaining immutable snapshot arrays for zero-allocation hot-path queries.
 */
public final class ProviderRegistry {

    private final ProviderSlot<PetRendererFactory> renderers = new ProviderSlot<>(new PetRendererFactory[0], null);
    private final ProviderSlot<PetAnimationProvider> petAnimators =
            new ProviderSlot<>(new PetAnimationProvider[0], null);
    private final ProviderSlot<PlayerAnimationProvider> playerAnimators =
            new ProviderSlot<>(new PlayerAnimationProvider[0], null);
    private final ProviderSlot<XpSourceAdapter> xpSources = new ProviderSlot<>(
            new XpSourceAdapter[0],
            Comparator.comparingInt(XpSourceAdapter::priority)
    );
    private final ProviderSlot<CurrencyProvider> currencies = new ProviderSlot<>(new CurrencyProvider[0], null);
    private final ProviderSlot<ProtectionProvider> protections = new ProviderSlot<>(new ProtectionProvider[0], null);
    private final ProviderSlot<BoostProvider> boosts = new ProviderSlot<>(new BoostProvider[0], null);
    private final ProviderSlot<PetPlaceholderProvider> placeholders =
            new ProviderSlot<>(new PetPlaceholderProvider[0], null);
    private final ProviderSlot<CustomItemResolver> customItemResolvers =
            new ProviderSlot<>(new CustomItemResolver[0], null);

    /**
     * Creates an empty provider registry for external and modular DeltaPets integrations.
     */
    public ProviderRegistry() {
    }

    /**
     * Registers a renderer factory under {@code id}.
     */
    public void registerRenderer(final @NotNull String id, final @NotNull PetRendererFactory factory) {
        renderers.register(id, factory);
    }

    /**
     * Finds the first registered renderer factory supporting {@code backend}, or {@code null} if unavailable.
     */
    public @Nullable PetRendererFactory findRenderer(final @NotNull PetRenderBackend backend) {
        Objects.requireNonNull(backend, "backend");
        final PetRendererFactory[] snapshot = renderers.snapshot();
        for (int i = 0; i < snapshot.length; i++) {
            if (snapshot[i].supports(backend)) return snapshot[i];
        }
        return null;
    }

    /**
     * Returns an unmodifiable view of all registered renderer factories.
     */
    public @NotNull @UnmodifiableView List<PetRendererFactory> renderers() {
        return renderers.view();
    }

    /**
     * Registers a pet animation provider under {@code id}.
     */
    public void registerPetAnimator(final @NotNull String id, final @NotNull PetAnimationProvider provider) {
        petAnimators.register(id, provider);
    }

    /**
     * Looks up a registered pet animation provider by identifier, or {@code null} if absent.
     */
    public @Nullable PetAnimationProvider findPetAnimator(final @NotNull String id) {
        return petAnimators.find(id);
    }

    /**
     * Returns an unmodifiable view of all registered pet animation providers.
     */
    public @NotNull @UnmodifiableView List<PetAnimationProvider> petAnimators() {
        return petAnimators.view();
    }

    /**
     * Registers a player animation provider under {@code id}.
     */
    public void registerPlayerAnimator(final @NotNull String id, final @NotNull PlayerAnimationProvider provider) {
        playerAnimators.register(id, provider);
    }

    /**
     * Looks up a registered player animation provider by identifier, or {@code null} if absent.
     */
    public @Nullable PlayerAnimationProvider findPlayerAnimator(final @NotNull String id) {
        return playerAnimators.find(id);
    }

    /**
     * Returns an unmodifiable view of all registered player animation providers.
     */
    public @NotNull @UnmodifiableView List<PlayerAnimationProvider> playerAnimators() {
        return playerAnimators.view();
    }

    /**
     * Registers an experience source adapter under {@code id}, ordered by priority.
     */
    public void registerXpSource(final @NotNull String id, final @NotNull XpSourceAdapter adapter) {
        xpSources.register(id, adapter);
    }

    /**
     * Returns an unmodifiable priority-ordered view of registered experience source adapters.
     */
    public @NotNull @UnmodifiableView List<XpSourceAdapter> xpSources() {
        return xpSources.view();
    }

    /**
     * Registers a currency provider under {@code id}.
     */
    public void registerCurrency(final @NotNull String id, final @NotNull CurrencyProvider provider) {
        currencies.register(id, provider);
    }

    /**
     * Looks up a registered currency provider by identifier, or {@code null} if absent.
     */
    public @Nullable CurrencyProvider findCurrency(final @NotNull String id) {
        return currencies.find(id);
    }

    /**
     * Returns an unmodifiable view of all registered currency providers.
     */
    public @NotNull @UnmodifiableView List<CurrencyProvider> currencies() {
        return currencies.view();
    }

    /**
     * Registers a protection provider under {@code id}.
     */
    public void registerProtection(final @NotNull String id, final @NotNull ProtectionProvider provider) {
        protections.register(id, provider);
    }

    /**
     * Returns an unmodifiable view of all registered protection providers.
     */
    public @NotNull @UnmodifiableView List<ProtectionProvider> protections() {
        return protections.view();
    }

    /**
     * Registers a boost provider under {@code id}.
     */
    public void registerBoostProvider(final @NotNull String id, final @NotNull BoostProvider provider) {
        boosts.register(id, provider);
    }

    /**
     * Unregisters a previously registered boost provider by {@code id}.
     */
    public boolean unregisterBoostProvider(final @NotNull String id) {
        return boosts.unregister(id);
    }

    /**
     * Returns an unmodifiable view of all registered boost providers.
     */
    public @NotNull @UnmodifiableView List<BoostProvider> boostProviders() {
        return boosts.view();
    }

    /**
     * Aggregates additive boost bonuses across all active providers starting from a baseline {@code 1.0}.
     */
    public double combinedMultiplier(final @NotNull UUID playerUuid, final @NotNull BoostType type) {
        Objects.requireNonNull(playerUuid, "playerUuid");
        Objects.requireNonNull(type, "type");
        final BoostProvider[] snapshot = boosts.snapshot();
        double total = 1.0;
        for (int i = 0; i < snapshot.length; i++) {
            final double bonus = snapshot[i].additiveBonus(playerUuid, type);
            if (Double.isFinite(bonus)) total += bonus;
        }
        return Math.max(0.0, total);
    }

    /**
     * Registers a placeholder provider under {@code id}.
     */
    public void registerPlaceholderProvider(final @NotNull String id, final @NotNull PetPlaceholderProvider provider) {
        placeholders.register(id, provider);
    }

    /**
     * Returns an unmodifiable view of all registered placeholder providers.
     */
    public @NotNull @UnmodifiableView List<PetPlaceholderProvider> placeholderProviders() {
        return placeholders.view();
    }

    /**
     * Registers a custom item resolver under {@code id}.
     */
    public void registerCustomItemResolver(final @NotNull String id, final @NotNull CustomItemResolver resolver) {
        customItemResolvers.register(id, resolver);
    }

    /**
     * Returns an unmodifiable view of all registered custom item resolvers.
     */
    public @NotNull @UnmodifiableView List<CustomItemResolver> customItemResolvers() {
        return customItemResolvers.view();
    }

    /**
     * Clears every registered provider across all categories.
     */
    public void clear() {
        renderers.clear();
        petAnimators.clear();
        playerAnimators.clear();
        xpSources.clear();
        currencies.clear();
        protections.clear();
        boosts.clear();
        placeholders.clear();
        customItemResolvers.clear();
    }

    private static final class ProviderSlot<T> {

        private final Object writeLock = new Object();
        private final Map<String, T> byId = new LinkedHashMap<>();
        private final T[] emptyArray;
        private final @Nullable Comparator<T> comparator;
        private volatile T[] snapshot;
        private volatile List<T> unmodifiableView = List.of();

        private ProviderSlot(final T[] emptyArray, final @Nullable Comparator<T> comparator) {
            this.emptyArray = emptyArray;
            this.comparator = comparator;
            this.snapshot = emptyArray;
        }

        private void register(final String id, final T provider) {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(provider, "provider");
            if (id.isBlank()) throw new IllegalArgumentException("provider id must not be blank");
            synchronized (writeLock) {
                byId.put(id, provider);
                refreshLocked();
            }
        }

        private boolean unregister(final String id) {
            Objects.requireNonNull(id, "id");
            synchronized (writeLock) {
                final T removed = byId.remove(id);
                if (removed == null) return false;
                refreshLocked();
                return true;
            }
        }

        private @Nullable T find(final String id) {
            Objects.requireNonNull(id, "id");
            synchronized (writeLock) {
                return byId.get(id);
            }
        }

        private T[] snapshot() {
            return snapshot;
        }

        private List<T> view() {
            return unmodifiableView;
        }

        private void clear() {
            synchronized (writeLock) {
                if (byId.isEmpty()) return;
                byId.clear();
                snapshot = emptyArray;
                unmodifiableView = List.of();
            }
        }

        private void refreshLocked() {
            if (byId.isEmpty()) {
                snapshot = emptyArray;
                unmodifiableView = List.of();
                return;
            }
            final T[] next = byId.values().toArray(emptyArray);
            if (comparator != null && next.length > 1) Arrays.sort(next, comparator);
            snapshot = next;
            unmodifiableView = List.of(next);
        }
    }
}
