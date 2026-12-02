package io.github.neoramm.deltapets.core.config;

import io.github.neoramm.deltapets.core.config.YamlStreamReader.YamlMap;
import io.github.neoramm.deltapets.storage.spi.StorageSettings;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.Reader;
import java.io.StringReader;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Translates {@code database.yml} configuration into validated {@link StorageSettings} instances.
 */
public final class StorageConfigLoader {

    private static final Set<String> SUPPORTED_BACKENDS = Set.of(
            StorageSettings.SQLITE,
            StorageSettings.H2,
            StorageSettings.MYSQL,
            StorageSettings.MARIADB,
            StorageSettings.POSTGRESQL,
            StorageSettings.MONGODB
    );

    private StorageConfigLoader() {
    }

    /**
     * Loads {@code database.yml} from disk and builds validated {@link StorageSettings}.
     */
    public static @NotNull StorageSettings load(final @NotNull Path file, final @NotNull Path dataDirectory) {
        Objects.requireNonNull(dataDirectory, "dataDirectory");
        return fromMap(YamlStreamReader.loadFile(file), dataDirectory);
    }

    /**
     * Parses {@code database.yml} content from a character reader into {@link StorageSettings}.
     */
    public static @NotNull StorageSettings parse(final @NotNull Reader reader, final @NotNull Path dataDirectory) {
        Objects.requireNonNull(dataDirectory, "dataDirectory");
        return fromMap(YamlStreamReader.parseMap("database.yml", reader), dataDirectory);
    }

    /**
     * Parses {@code database.yml} content from a YAML string into {@link StorageSettings}.
     */
    public static @NotNull StorageSettings parse(final @NotNull String yaml, final @NotNull Path dataDirectory) {
        Objects.requireNonNull(yaml, "yaml");
        return parse(new StringReader(yaml), dataDirectory);
    }

    private static StorageSettings fromMap(final YamlMap root, final Path dataDirectory) {
        final String rawBackend = firstNonBlank(root.optionalString("type"), root.optionalString("backend"), "SQLITE");
        final String backendType = rawBackend.trim().toUpperCase(Locale.ROOT);
        if (!SUPPORTED_BACKENDS.contains(backendType)) {
            throw new IllegalArgumentException("Unsupported storage backend type: " + rawBackend);
        }

        final YamlMap pool = root.sectionOrEmpty("pool");
        final YamlMap redis = root.sectionOrEmpty("redis");

        final String host = blankToNull(root.optionalString("host"));
        final String database = blankToNull(root.optionalString("database"));
        final String username = blankToNull(root.optionalString("username"));
        final String password = root.optionalString("password");
        final String tablePrefix = firstNonBlank(root.optionalString("table-prefix"), "dp_");
        final String rawJdbcUrl = firstNonBlankOrNull(
                root.optionalString("jdbc-url"),
                root.optionalString("url"),
                root.optionalString("uri")
        );

        final boolean embedded = isEmbeddedBackend(backendType);
        final String jdbcUrl = resolveJdbcUrl(backendType, rawJdbcUrl, host, database, root, dataDirectory);
        final String effectiveHost = embedded ? null : host;
        final int port = embedded ? 0 : resolvePort(backendType, host, root);

        final int defaultPoolSize = embedded ? 1 : 10;
        final int poolMaxSize = pool.contains("max-size")
                ? pool.intValue("max-size", defaultPoolSize)
                : root.intValue("pool-max-size", defaultPoolSize);
        final long connectionTimeoutMillis = pool.contains("connection-timeout-millis")
                ? pool.longValue("connection-timeout-millis", 5_000L)
                : root.longValue("connection-timeout-millis", 5_000L);
        final long writeBehindDelayMillis = root.longValue("write-behind-delay-millis", 250L);
        final String redisUri = firstNonBlankOrNull(
                redis.optionalString("uri"),
                root.optionalString("redis-uri"),
                null
        );

        return new StorageSettings(
                backendType,
                jdbcUrl,
                effectiveHost,
                port,
                database,
                username,
                password,
                tablePrefix,
                poolMaxSize,
                connectionTimeoutMillis,
                writeBehindDelayMillis,
                redisUri
        );
    }

    private static @Nullable String resolveJdbcUrl(
            final String backendType,
            final @Nullable String explicitUrl,
            final @Nullable String host,
            final @Nullable String database,
            final YamlMap root,
            final Path dataDirectory
    ) {
        if (explicitUrl != null) return explicitUrl;
        if (StorageSettings.SQLITE.equals(backendType)) {
            final String fileName = firstNonBlank(root.optionalString("file"), "deltapets.db");
            return "jdbc:sqlite:" + dataDirectory.resolve(fileName).toAbsolutePath().normalize();
        }
        if (StorageSettings.H2.equals(backendType)) {
            final String fileName = firstNonBlank(root.optionalString("file"), "deltapets");
            return "jdbc:h2:file:" + dataDirectory.resolve(fileName).toAbsolutePath().normalize();
        }
        if (host != null && database != null) return null;
        return null;
    }

    private static int resolvePort(final String backendType, final @Nullable String host, final YamlMap root) {
        if (root.contains("port")) return root.intValue("port", 0);
        if (host == null) return 0;
        return switch (backendType) {
            case StorageSettings.MYSQL, StorageSettings.MARIADB -> 3306;
            case StorageSettings.POSTGRESQL -> 5432;
            case StorageSettings.MONGODB -> 27017;
            default -> 0;
        };
    }

    private static boolean isEmbeddedBackend(final String backendType) {
        return StorageSettings.SQLITE.equals(backendType) || StorageSettings.H2.equals(backendType);
    }

    private static @Nullable String blankToNull(final @Nullable String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private static String firstNonBlank(final @Nullable String a, final String fallback) {
        return a != null && !a.isBlank() ? a : fallback;
    }

    private static String firstNonBlank(final @Nullable String a, final @Nullable String b, final String fallback) {
        if (a != null && !a.isBlank()) return a;
        if (b != null && !b.isBlank()) return b;
        return fallback;
    }

    private static @Nullable String firstNonBlankOrNull(
            final @Nullable String a,
            final @Nullable String b,
            final @Nullable String c
    ) {
        if (a != null && !a.isBlank()) return a;
        if (b != null && !b.isBlank()) return b;
        if (c != null && !c.isBlank()) return c;
        return null;
    }
}
