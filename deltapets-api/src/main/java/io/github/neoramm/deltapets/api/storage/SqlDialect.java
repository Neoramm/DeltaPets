package io.github.neoramm.deltapets.api.storage;

/**
 * SQL dialects supported by modular schema migrations.
 */
public enum SqlDialect {
  /**
   * Embedded SQLite database dialect.
   */
  SQLITE,
  /**
   * Embedded H2 database dialect.
   */
  H2,
  /**
   * MySQL server database dialect.
   */
  MYSQL,
  /**
   * MariaDB server database dialect.
   */
  MARIADB,
  /**
   * PostgreSQL server database dialect.
   */
  POSTGRESQL
}
