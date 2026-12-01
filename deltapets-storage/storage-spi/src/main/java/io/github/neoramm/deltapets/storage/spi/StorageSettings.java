package io.github.neoramm.deltapets.storage.spi;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Typed, configuration-agnostic storage and connection pool settings shared across database backends.
 */
public record StorageSettings(
        @NotNull String backendType,
        @Nullable String jdbcUrl,
        @Nullable String host,
        int port,
        @Nullable String database,
        @Nullable String username,
        @Nullable String password,
        @NotNull String tablePrefix,
        int poolMaxSize,
        long connectionTimeoutMillis,
        long writeBehindDelayMillis,
        @Nullable String redisUri
) {

    /**
     * Built-in identifier for embedded SQLite storage.
     */
    public static final String SQLITE = "SQLITE";

    /**
     * Built-in identifier for embedded H2 storage.
     */
    public static final String H2 = "H2";

    /**
     * Built-in identifier for MySQL server storage.
     */
    public static final String MYSQL = "MYSQL";

    /**
     * Built-in identifier for MariaDB server storage.
     */
    public static final String MARIADB = "MARIADB";

    /**
     * Built-in identifier for PostgreSQL server storage.
     */
    public static final String POSTGRESQL = "POSTGRESQL";

    /**
     * Built-in identifier for MongoDB document storage.
     */
    public static final String MONGODB = "MONGODB";

    /**
     * Validates endpoint parameters, port ranges, non-blank table prefix, and positive timing limits.
     */
    public StorageSettings {
        Objects.requireNonNull(backendType, "backendType");
        Objects.requireNonNull(tablePrefix, "tablePrefix");
        if (backendType.isBlank()) throw new IllegalArgumentException("backendType must not be blank");
        if (tablePrefix.isBlank()) throw new IllegalArgumentException("tablePrefix must not be blank");
        if (jdbcUrl != null && jdbcUrl.isBlank()) throw new IllegalArgumentException("jdbcUrl must not be blank");
        if (host != null && host.isBlank()) throw new IllegalArgumentException("host must not be blank");
        if (database != null && database.isBlank()) throw new IllegalArgumentException("database must not be blank");
        if (redisUri != null && redisUri.isBlank()) throw new IllegalArgumentException("redisUri must not be blank");
        if (port < 0 || port > 65535) throw new IllegalArgumentException("port must be between 0 and 65535");
        if (host != null && port < 1) {
            throw new IllegalArgumentException("port must be between 1 and 65535 when host is provided");
        }
        if (jdbcUrl == null && (host == null || database == null)) {
            throw new IllegalArgumentException("Either jdbcUrl or host and database must be provided");
        }
        if (poolMaxSize < 1) throw new IllegalArgumentException("poolMaxSize must be >= 1");
        if (connectionTimeoutMillis <= 0L) throw new IllegalArgumentException("connectionTimeoutMillis must be > 0");
        if (writeBehindDelayMillis <= 0L) throw new IllegalArgumentException("writeBehindDelayMillis must be > 0");
    }

    @Override
    public @NotNull String toString() {
        return "StorageSettings["
                + "backendType=" + backendType
                + ", jdbcUrl=" + redactUriCredentials(jdbcUrl)
                + ", host=" + host
                + ", port=" + port
                + ", database=" + database
                + ", username=" + username
                + ", password=" + (password == null ? null : "***")
                + ", tablePrefix=" + tablePrefix
                + ", poolMaxSize=" + poolMaxSize
                + ", connectionTimeoutMillis=" + connectionTimeoutMillis
                + ", writeBehindDelayMillis=" + writeBehindDelayMillis
                + ", redisUri=" + redactUriCredentials(redisUri)
                + "]";
    }

    private static @Nullable String redactUriCredentials(final @Nullable String uri) {
        if (uri == null) return null;
        final int schemeEnd = uri.indexOf("://");
        if (schemeEnd < 0) return uri;
        final int authorityStart = schemeEnd + 3;
        final int atIndex = uri.indexOf('@', authorityStart);
        if (atIndex < 0) return uri;
        final int slashIndex = uri.indexOf('/', authorityStart);
        if (slashIndex >= 0 && atIndex > slashIndex) return uri;
        return uri.substring(0, authorityStart) + "***@" + uri.substring(atIndex + 1);
    }
}
