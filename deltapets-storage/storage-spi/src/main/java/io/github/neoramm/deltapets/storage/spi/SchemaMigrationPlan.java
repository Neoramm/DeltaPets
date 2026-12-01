package io.github.neoramm.deltapets.storage.spi;

import io.github.neoramm.deltapets.api.storage.SchemaMigration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Deterministically ordered migration plan containing validated schema steps exclusively for active modules.
 */
public final class SchemaMigrationPlan {

    private static final Comparator<SchemaMigration> MIGRATION_ORDER =
            Comparator.comparing(SchemaMigration::moduleId).thenComparingInt(SchemaMigration::version);

    private final List<SchemaMigration> migrations;
    private final Set<String> moduleIds;

    private SchemaMigrationPlan(final List<SchemaMigration> migrations, final Set<String> moduleIds) {
        this.migrations = migrations;
        this.moduleIds = moduleIds;
    }

    /**
     * Builds a validated, deterministically sorted migration plan from the provided migrations.
     */
    public static @NotNull SchemaMigrationPlan of(final @NotNull Collection<? extends SchemaMigration> migrations) {
        Objects.requireNonNull(migrations, "migrations");
        if (migrations.isEmpty()) return new SchemaMigrationPlan(List.of(), Set.of());
        final List<SchemaMigration> sorted = new ArrayList<>(migrations.size());
        for (final SchemaMigration migration : migrations) {
            validateMigration(migration);
            sorted.add(migration);
        }
        return finalizeSortedPlan(sorted);
    }

    /**
     * Builds a deterministic migration plan including only migrations owned by {@code activeModules}.
     */
    public static @NotNull SchemaMigrationPlan forActiveModules(
            final @NotNull Collection<? extends SchemaMigration> migrations,
            final @NotNull Set<String> activeModules
    ) {
        Objects.requireNonNull(migrations, "migrations");
        Objects.requireNonNull(activeModules, "activeModules");
        if (migrations.isEmpty() || activeModules.isEmpty()) return new SchemaMigrationPlan(List.of(), Set.of());
        final List<SchemaMigration> filtered = new ArrayList<>(migrations.size());
        for (final SchemaMigration migration : migrations) {
            Objects.requireNonNull(migration, "migration");
            final String moduleId = Objects.requireNonNull(migration.moduleId(), "migration.moduleId");
            if (moduleId.isBlank()) throw new IllegalArgumentException("migration moduleId must not be blank");
            if (!activeModules.contains(moduleId)) continue;
            if (migration.version() <= 0) {
                throw new IllegalArgumentException("migration version must be > 0 for module " + moduleId);
            }
            filtered.add(migration);
        }
        if (filtered.isEmpty()) return new SchemaMigrationPlan(List.of(), Set.of());
        return finalizeSortedPlan(filtered);
    }

    /**
     * Returns an unmodifiable list of planned migrations sorted by {@code (moduleId, version)}.
     */
    public @NotNull @Unmodifiable List<SchemaMigration> migrations() {
        return migrations;
    }

    /**
     * Returns an unmodifiable list of ordered migrations belonging to the specified module.
     */
    public @NotNull @Unmodifiable List<SchemaMigration> migrationsFor(final @NotNull String moduleId) {
        Objects.requireNonNull(moduleId, "moduleId");
        final int size = migrations.size();
        int start = -1;
        int end = -1;
        for (int i = 0; i < size; i++) {
            if (migrations.get(i).moduleId().equals(moduleId)) {
                if (start == -1) start = i;
                end = i + 1;
            } else if (start != -1) break;
        }
        if (start == -1) return List.of();
        return migrations.subList(start, end);
    }

    /**
     * Returns an unmodifiable set of module identifiers represented in this migration plan.
     */
    public @NotNull @Unmodifiable Set<String> moduleIds() {
        return moduleIds;
    }

    /**
     * Checks whether this plan contains zero schema migrations.
     */
    public boolean isEmpty() {
        return migrations.isEmpty();
    }

    /**
     * Returns the total number of schema migrations included in this plan.
     */
    public int size() {
        return migrations.size();
    }

    @Override
    public boolean equals(final Object other) {
        if (this == other) return true;
        if (!(other instanceof final SchemaMigrationPlan that)) return false;
        return migrations.equals(that.migrations);
    }

    @Override
    public int hashCode() {
        return migrations.hashCode();
    }

    @Override
    public @NotNull String toString() {
        return "SchemaMigrationPlan[migrations=" + migrations + "]";
    }

    private static void validateMigration(final SchemaMigration migration) {
        Objects.requireNonNull(migration, "migration");
        final String moduleId = Objects.requireNonNull(migration.moduleId(), "migration.moduleId");
        if (moduleId.isBlank()) throw new IllegalArgumentException("migration moduleId must not be blank");
        if (migration.version() <= 0) {
            throw new IllegalArgumentException("migration version must be > 0 for module " + moduleId);
        }
    }

    private static SchemaMigrationPlan finalizeSortedPlan(final List<SchemaMigration> list) {
        list.sort(MIGRATION_ORDER);
        final Set<String> modules = new LinkedHashSet<>();
        SchemaMigration previous = null;
        for (int i = 0; i < list.size(); i++) {
            final SchemaMigration current = list.get(i);
            if (previous != null
                    && previous.version() == current.version()
                    && previous.moduleId().equals(current.moduleId())) {
                throw new IllegalArgumentException(
                        "Duplicate migration version " + current.version() + " for module " + current.moduleId()
                );
            }
            modules.add(current.moduleId());
            previous = current;
        }
        return new SchemaMigrationPlan(List.copyOf(list), Collections.unmodifiableSet(modules));
    }
}
