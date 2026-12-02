package io.github.neoramm.deltapets.core.module;

import io.github.neoramm.deltapets.api.module.FeatureModule;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Lazy registration descriptor enabling dependency validation before instantiating feature modules.
 */
public record ModuleDescriptor(
        @NotNull String id,
        @NotNull @Unmodifiable Set<String> dependencies,
        @NotNull @Unmodifiable Set<String> optionalHooks,
        @NotNull Supplier<FeatureModule> factory
) {

    /**
     * Validates module identifier, dependency/hook sets, and instantiation supplier.
     */
    public ModuleDescriptor {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(dependencies, "dependencies");
        Objects.requireNonNull(optionalHooks, "optionalHooks");
        Objects.requireNonNull(factory, "factory");
        if (id.isBlank()) throw new IllegalArgumentException("id must not be blank");
        for (final String dependency : dependencies) {
            if (dependency == null || dependency.isBlank()) {
                throw new IllegalArgumentException("dependency identifiers must not be blank");
            }
        }
        for (final String hook : optionalHooks) {
            if (hook == null || hook.isBlank()) {
                throw new IllegalArgumentException("optionalHook identifiers must not be blank");
            }
        }
        dependencies = Set.copyOf(dependencies);
        optionalHooks = Set.copyOf(optionalHooks);
    }

    /**
     * Creates a descriptor for a module with no dependencies or optional external hooks.
     */
    public static @NotNull ModuleDescriptor of(
            final @NotNull String id,
            final @NotNull Supplier<FeatureModule> factory
    ) {
        return new ModuleDescriptor(id, Set.of(), Set.of(), factory);
    }

    /**
     * Creates a descriptor for a module declaring required module dependencies.
     */
    public static @NotNull ModuleDescriptor of(
            final @NotNull String id,
            final @NotNull Set<String> dependencies,
            final @NotNull Supplier<FeatureModule> factory
    ) {
        return new ModuleDescriptor(id, dependencies, Set.of(), factory);
    }
}
