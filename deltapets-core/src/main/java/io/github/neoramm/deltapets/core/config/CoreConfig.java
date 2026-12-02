package io.github.neoramm.deltapets.core.config;

import io.github.neoramm.deltapets.core.config.YamlStreamReader.YamlMap;
import io.github.neoramm.deltapets.storage.spi.SessionLockService;
import org.jetbrains.annotations.NotNull;

import java.io.Reader;
import java.io.StringReader;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;

/**
 * Core plugin runtime, throttling, language, and multi-server session synchronization settings.
 */
public record CoreConfig(
        @NotNull String defaultLanguage,
        long baseCooldownMillis,
        double adaptiveMsptThreshold,
        int maxBatchSizePerTick,
        @NotNull String serverId,
        @NotNull SyncMode syncMode,
        long sessionLockTtlMillis,
        long sessionLockAwaitTimeoutMillis
) {

    /**
     * Default locale code used when a player has no explicit language preference.
     */
    public static final String DEFAULT_LANGUAGE = "en_US";

    /**
     * Default adaptive MSPT threshold above which non-critical packet updates throttle.
     */
    public static final double DEFAULT_ADAPTIVE_MSPT_THRESHOLD = 42.0;

    /**
     * Validates locale, positive MSPT/batch bounds, server identifier, and lock timings.
     */
    public CoreConfig {
        Objects.requireNonNull(defaultLanguage, "defaultLanguage");
        Objects.requireNonNull(serverId, "serverId");
        Objects.requireNonNull(syncMode, "syncMode");
        if (defaultLanguage.isBlank()) throw new IllegalArgumentException("defaultLanguage must not be blank");
        if (baseCooldownMillis < 0L) throw new IllegalArgumentException("baseCooldownMillis must be >= 0");
        if (!Double.isFinite(adaptiveMsptThreshold) || adaptiveMsptThreshold <= 0.0) {
            throw new IllegalArgumentException("adaptiveMsptThreshold must be finite and > 0.0");
        }
        if (maxBatchSizePerTick < 1) throw new IllegalArgumentException("maxBatchSizePerTick must be >= 1");
        if (serverId.isBlank()) throw new IllegalArgumentException("serverId must not be blank");
        if (sessionLockTtlMillis <= 0L) throw new IllegalArgumentException("sessionLockTtlMillis must be > 0");
        if (sessionLockAwaitTimeoutMillis < 0L) {
            throw new IllegalArgumentException("sessionLockAwaitTimeoutMillis must be >= 0");
        }
    }

    /**
     * Returns baseline single-server defaults for core plugin configuration.
     */
    public static @NotNull CoreConfig defaults() {
        return new CoreConfig(
                DEFAULT_LANGUAGE,
                1_000L,
                DEFAULT_ADAPTIVE_MSPT_THRESHOLD,
                64,
                "default",
                SyncMode.NONE,
                10_000L,
                SessionLockService.DEFAULT_TRANSFER_TIMEOUT_MILLIS
        );
    }

    /**
     * Loads and validates {@code config.yml} from the given filesystem path.
     */
    public static @NotNull CoreConfig load(final @NotNull Path file) {
        return fromMap(YamlStreamReader.loadFile(file));
    }

    /**
     * Parses and validates {@code config.yml} content from a character reader.
     */
    public static @NotNull CoreConfig parse(final @NotNull Reader reader) {
        return fromMap(YamlStreamReader.parseMap("config.yml", reader));
    }

    /**
     * Parses and validates {@code config.yml} content from a YAML string.
     */
    public static @NotNull CoreConfig parse(final @NotNull String yaml) {
        Objects.requireNonNull(yaml, "yaml");
        return parse(new StringReader(yaml));
    }

    private static CoreConfig fromMap(final YamlMap root) {
        final YamlMap perf = root.sectionOrEmpty("performance");
        final YamlMap sync = root.sectionOrEmpty("sync");

        final String defaultLanguage = firstString(root, "language", "default-language", DEFAULT_LANGUAGE);
        final long baseCooldownMillis = root.longValue("base-cooldown-millis", 1_000L);
        final double msptThreshold = perf.contains("adaptive-mspt-threshold")
                ? perf.doubleValue("adaptive-mspt-threshold", DEFAULT_ADAPTIVE_MSPT_THRESHOLD)
                : root.doubleValue("adaptive-mspt-threshold", DEFAULT_ADAPTIVE_MSPT_THRESHOLD);
        final int maxBatchSize = perf.contains("max-batch-size-per-tick")
                ? perf.intValue("max-batch-size-per-tick", 64)
                : root.intValue("max-batch-size-per-tick", 64);

        final String serverId = sync.contains("server-id")
                ? sync.string("server-id", "default")
                : root.string("server-id", "default");
        final String rawSyncMode = sync.contains("mode")
                ? sync.optionalString("mode")
                : root.optionalString("sync-mode");
        final SyncMode syncMode = rawSyncMode == null ? SyncMode.NONE : SyncMode.parse(rawSyncMode);
        final long lockTtlMillis = sync.contains("session-lock-ttl-millis")
                ? sync.longValue("session-lock-ttl-millis", 10_000L)
                : root.longValue("session-lock-ttl-millis", 10_000L);
        final long defaultAwait = SessionLockService.DEFAULT_TRANSFER_TIMEOUT_MILLIS;
        final long lockAwaitMillis = sync.contains("session-lock-await-timeout-millis")
                ? sync.longValue("session-lock-await-timeout-millis", defaultAwait)
                : root.longValue("session-lock-await-timeout-millis", defaultAwait);

        return new CoreConfig(
                defaultLanguage,
                baseCooldownMillis,
                msptThreshold,
                maxBatchSize,
                serverId,
                syncMode,
                lockTtlMillis,
                lockAwaitMillis
        );
    }

    private static String firstString(
            final YamlMap root,
            final String primary,
            final String secondary,
            final String fallback
    ) {
        final String first = root.optionalString(primary);
        if (first != null) return first;
        final String second = root.optionalString(secondary);
        return second == null ? fallback : second;
    }

    /**
     * Multi-server coordination transport mode used during cross-server pet transfers.
     */
    public enum SyncMode {
        /**
         * Single-server standalone mode with zero proxy messaging or Redis traffic.
         */
        NONE,
        /**
         * Proxy plugin messaging channel synchronization (Velocity or BungeeCord).
         */
        PROXY_CHANNEL,
        /**
         * Redis Pub/Sub and distributed lock synchronization across proxy backend servers.
         */
        REDIS;

        /**
         * Parses a synchronization mode token from configuration text.
         */
        public static @NotNull SyncMode parse(final @NotNull String raw) {
            Objects.requireNonNull(raw, "raw");
            return switch (raw.trim().toLowerCase(Locale.ROOT).replace('_', '-')) {
                case "none", "disabled", "single", "standalone", "off" -> NONE;
                case "proxy", "proxy-channel", "plugin-message", "velocity" -> PROXY_CHANNEL;
                case "redis" -> REDIS;
                default -> throw new IllegalArgumentException("Unknown sync mode: " + raw);
            };
        }
    }
}
