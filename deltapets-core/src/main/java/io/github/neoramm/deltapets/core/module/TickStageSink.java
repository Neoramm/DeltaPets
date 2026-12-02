package io.github.neoramm.deltapets.core.module;

import io.github.neoramm.deltapets.api.tick.PetTickStage;
import org.jetbrains.annotations.NotNull;

/**
 * Callback interface bridging modular tick stage registration to the compiled pet tick pipeline.
 */
public interface TickStageSink {

    /**
     * Registers a per-tick stage owned by {@code moduleId} with the specified priority.
     */
    void registerStage(final @NotNull String moduleId, final @NotNull PetTickStage stage, final int priority);

    /**
     * Removes every per-tick stage previously registered by {@code moduleId}.
     */
    void unregisterModule(final @NotNull String moduleId);

    /**
     * Recompiles the underlying stage execution snapshot after module lifecycle changes.
     */
    default void recompile() {
    }
}
