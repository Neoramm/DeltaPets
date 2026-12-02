package io.github.neoramm.deltapets.core.scheduler;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Startup-cached capability detector identifying Folia region threading versus standard Paper or legacy schedulers.
 */
public final class PaperFoliaDetector {

    private static final boolean FOLIA_CLASS_PRESENT = detectClass(
            "io.papermc.paper.threadedregions.RegionizedServer"
    );
    private static final boolean THREADED_SCHEDULER_API_PRESENT = detectThreadedSchedulerApi();
    private static final PaperFoliaDetector RUNTIME_DEFAULT = forCapabilities(
            FOLIA_CLASS_PRESENT,
            THREADED_SCHEDULER_API_PRESENT
    );

    private final boolean folia;
    private final boolean threadedRegionSchedulers;
    private final RuntimeMode mode;

    private PaperFoliaDetector(final boolean folia, final boolean threadedRegionSchedulers) {
        this.folia = folia;
        this.threadedRegionSchedulers = threadedRegionSchedulers;
        if (folia && threadedRegionSchedulers) this.mode = RuntimeMode.FOLIA;
        else if (threadedRegionSchedulers) this.mode = RuntimeMode.PAPER_THREADED_API;
        else this.mode = RuntimeMode.BUKKIT_LEGACY;
    }

    /**
     * Returns the runtime scheduler capabilities detected once during class initialization.
     */
    public static @NotNull PaperFoliaDetector detect() {
        return RUNTIME_DEFAULT;
    }

    /**
     * Evaluates scheduler capabilities against the provided {@link Server} instance without runtime reflection.
     */
    public static @NotNull PaperFoliaDetector detect(final @NotNull Server server) {
        Objects.requireNonNull(server, "server");
        if (!THREADED_SCHEDULER_API_PRESENT) return forCapabilities(false, false);
        final boolean hasServerSchedulers = server.getGlobalRegionScheduler() != null
                && server.getRegionScheduler() != null
                && server.getAsyncScheduler() != null;
        return forCapabilities(FOLIA_CLASS_PRESENT && hasServerSchedulers, hasServerSchedulers);
    }

    /**
     * Creates a detector with explicit capability flags for deterministic unit testing.
     */
    public static @NotNull PaperFoliaDetector forCapabilities(
            final boolean folia,
            final boolean threadedRegionSchedulers
    ) {
        return new PaperFoliaDetector(folia, threadedRegionSchedulers);
    }

    /**
     * Returns {@code true} when Folia's regionized multi-threaded server runtime is active.
     */
    public boolean isFolia() {
        return folia;
    }

    /**
     * Returns {@code true} when Paper's global, region, entity, and async schedulers are supported.
     */
    public boolean supportsThreadedRegionSchedulers() {
        return threadedRegionSchedulers;
    }

    /**
     * Returns the resolved scheduling backend category for this runtime environment.
     */
    public @NotNull RuntimeMode mode() {
        return mode;
    }

    private static boolean detectClass(final String className) {
        try {
            Class.forName(className, false, PaperFoliaDetector.class.getClassLoader());
            return true;
        } catch (final ClassNotFoundException ignored) {
            return false;
        }
    }

    private static boolean detectThreadedSchedulerApi() {
        try {
            Server.class.getMethod("getGlobalRegionScheduler");
            Server.class.getMethod("getRegionScheduler");
            Server.class.getMethod("getAsyncScheduler");
            Server.class.getMethod("isOwnedByCurrentRegion", Location.class);
            Entity.class.getMethod("getScheduler");
            return true;
        } catch (final NoSuchMethodException ignored) {
            return false;
        }
    }

    /**
     * Categorizes the active platform threading and task scheduling model.
     */
    public enum RuntimeMode {
        /**
         * Folia multi-threaded regionized server runtime.
         */
        FOLIA,
        /**
         * Paper server supporting the threaded-regions scheduler API on a single tick thread.
         */
        PAPER_THREADED_API,
        /**
         * Legacy Bukkit scheduler fallback without Paper threaded-region APIs.
         */
        BUKKIT_LEGACY
    }
}
