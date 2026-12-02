package io.github.neoramm.deltapets.core.module;

import io.github.neoramm.deltapets.api.module.FeatureModule;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Validates module dependency graphs as DAGs and computes deterministic enable and disable orders.
 */
public final class DependencyGraphValidator {

    private DependencyGraphValidator() {
    }

    /**
     * Validates all provided modules as enabled and returns deterministic enable and disable orders.
     */
    public static @NotNull Resolution<FeatureModule> resolve(
            final @NotNull Collection<? extends FeatureModule> modules
    ) {
        return resolve(modules, Set.of());
    }

    /**
     * Validates modules excluding {@code disabledModuleIds}, failing if any enabled module needs a disabled one.
     */
    public static @NotNull Resolution<FeatureModule> resolve(
            final @NotNull Collection<? extends FeatureModule> modules,
            final @NotNull Set<String> disabledModuleIds
    ) {
        Objects.requireNonNull(modules, "modules");
        Objects.requireNonNull(disabledModuleIds, "disabledModuleIds");
        return solve(
                modules,
                FeatureModule::id,
                FeatureModule::dependencies,
                id -> !disabledModuleIds.contains(id)
        );
    }

    /**
     * Validates registered descriptors against {@code enabledModuleIds} prior to module instantiation.
     */
    public static @NotNull Resolution<ModuleDescriptor> resolveDescriptors(
            final @NotNull Collection<ModuleDescriptor> descriptors,
            final @NotNull Set<String> enabledModuleIds
    ) {
        Objects.requireNonNull(descriptors, "descriptors");
        Objects.requireNonNull(enabledModuleIds, "enabledModuleIds");
        return solve(
                descriptors,
                ModuleDescriptor::id,
                ModuleDescriptor::dependencies,
                enabledModuleIds::contains
        );
    }

    private static <T> Resolution<T> solve(
            final Collection<? extends T> items,
            final Function<T, String> idExtractor,
            final Function<T, Set<String>> depsExtractor,
            final Predicate<String> isEnabled
    ) {
        if (items.isEmpty()) return new Resolution<>(List.of(), List.of());

        final Map<String, T> allKnown = new LinkedHashMap<>(items.size() * 2);
        final Map<String, T> enabled = new LinkedHashMap<>(items.size() * 2);

        for (final T item : items) {
            Objects.requireNonNull(item, "module");
            final String id = Objects.requireNonNull(idExtractor.apply(item), "module.id");
            if (id.isBlank()) throw new IllegalArgumentException("module id must not be blank");
            if (allKnown.putIfAbsent(id, item) != null) {
                throw new IllegalStateException("Duplicate module identifier: " + id);
            }
            if (isEnabled.test(id)) enabled.put(id, item);
        }
        if (enabled.isEmpty()) return new Resolution<>(List.of(), List.of());

        final Map<String, Integer> inDegree = new HashMap<>(enabled.size() * 2);
        final Map<String, List<String>> dependents = new HashMap<>(enabled.size() * 2);
        final Map<String, Set<String>> enabledDeps = new HashMap<>(enabled.size() * 2);

        for (final Map.Entry<String, T> entry : enabled.entrySet()) {
            final String id = entry.getKey();
            final Set<String> deps = Objects.requireNonNull(depsExtractor.apply(entry.getValue()), "dependencies");
            enabledDeps.put(id, deps);
            inDegree.put(id, deps.size());

            for (final String depId : deps) {
                Objects.requireNonNull(depId, "dependency id");
                if (depId.isBlank()) {
                    throw new IllegalArgumentException("Blank dependency declared by module '" + id + "'");
                }
                if (depId.equals(id)) {
                    throw new IllegalStateException("Dependency cycle detected: " + id + " -> " + id);
                }
                if (!allKnown.containsKey(depId)) {
                    throw new IllegalStateException("Module '" + id + "' depends on missing module '" + depId + "'");
                }
                if (!enabled.containsKey(depId)) {
                    throw new IllegalStateException("Module '" + id + "' depends on disabled module '" + depId + "'");
                }
                dependents.computeIfAbsent(depId, ignored -> new ArrayList<>(2)).add(id);
            }
        }

        final PriorityQueue<String> ready = new PriorityQueue<>(enabled.size());
        for (final Map.Entry<String, Integer> entry : inDegree.entrySet()) {
            if (entry.getValue() == 0) ready.add(entry.getKey());
        }

        final List<T> enableOrder = new ArrayList<>(enabled.size());
        while (!ready.isEmpty()) {
            final String currentId = ready.poll();
            enableOrder.add(enabled.get(currentId));
            final List<String> children = dependents.get(currentId);
            if (children == null) continue;
            for (int i = 0; i < children.size(); i++) {
                final String childId = children.get(i);
                final int remaining = inDegree.get(childId) - 1;
                inDegree.put(childId, remaining);
                if (remaining == 0) ready.add(childId);
            }
        }

        if (enableOrder.size() < enabled.size()) {
            throw new IllegalStateException("Dependency cycle detected: " + describeCycle(enabledDeps, inDegree));
        }

        final List<T> immutableEnable = List.copyOf(enableOrder);
        final List<T> immutableDisable = List.copyOf(immutableEnable.reversed());
        return new Resolution<>(immutableEnable, immutableDisable);
    }

    private static String describeCycle(
            final Map<String, Set<String>> dependencies,
            final Map<String, Integer> inDegree
    ) {
        final Map<String, Integer> state = new HashMap<>(dependencies.size() * 2);
        final List<String> stack = new ArrayList<>();
        final List<String> candidates = new ArrayList<>();
        for (final Map.Entry<String, Integer> entry : inDegree.entrySet()) {
            if (entry.getValue() > 0) candidates.add(entry.getKey());
        }
        candidates.sort(String::compareTo);
        for (int i = 0; i < candidates.size(); i++) {
            final String start = candidates.get(i);
            if (state.getOrDefault(start, 0) != 0) continue;
            final String cycle = findCycleDfs(start, dependencies, inDegree, state, stack);
            if (cycle != null) return cycle;
        }
        return "cyclic dependency graph";
    }

    private static String findCycleDfs(
            final String node,
            final Map<String, Set<String>> dependencies,
            final Map<String, Integer> inDegree,
            final Map<String, Integer> state,
            final List<String> stack
    ) {
        state.put(node, 1);
        stack.add(node);
        final List<String> sortedDeps = new ArrayList<>(dependencies.get(node));
        sortedDeps.sort(String::compareTo);
        for (int i = 0; i < sortedDeps.size(); i++) {
            final String dep = sortedDeps.get(i);
            if (inDegree.getOrDefault(dep, 0) == 0) continue;
            final int depState = state.getOrDefault(dep, 0);
            if (depState == 1) {
                final int cycleStart = stack.indexOf(dep);
                final StringBuilder path = new StringBuilder();
                for (int j = cycleStart; j < stack.size(); j++) {
                    if (j > cycleStart) path.append(" -> ");
                    path.append(stack.get(j));
                }
                path.append(" -> ").append(dep);
                return path.toString();
            }
            if (depState == 0) {
                final String found = findCycleDfs(dep, dependencies, inDegree, state, stack);
                if (found != null) return found;
            }
        }
        stack.removeLast();
        state.put(node, 2);
        return null;
    }

    /**
     * Deterministic topological ordering of validated modules for startup and reverse shutdown.
     */
    public record Resolution<T>(
            @NotNull @Unmodifiable List<T> enableOrder,
            @NotNull @Unmodifiable List<T> disableOrder
    ) {

        /**
         * Creates immutable snapshots of the resolved startup and shutdown module lists.
         */
        public Resolution {
            Objects.requireNonNull(enableOrder, "enableOrder");
            Objects.requireNonNull(disableOrder, "disableOrder");
            enableOrder = List.copyOf(enableOrder);
            disableOrder = List.copyOf(disableOrder);
        }
    }
}
