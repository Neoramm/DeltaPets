package io.github.neoramm.deltapets.api.storage;

import org.jetbrains.annotations.NotNull;

/**
 * Versioned schema migration owned and applied exclusively when its module is active.
 */
public interface SchemaMigration {

  /**
   * Returns the identifier of the module owning this schema migration.
   */
  @NotNull String moduleId();

  /**
   * Returns the monotonically ordered migration version within the owning module.
   */
  int version();

  /**
   * Returns a short human-readable summary describing the schema change.
   */
  @NotNull String description();

  /**
   * Returns the DDL statements to execute for the target SQL dialect.
   */
  @NotNull String sql(final @NotNull SqlDialect dialect);
}
