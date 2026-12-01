package io.github.neoramm.deltapets.api.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.List;
import java.util.Objects;

/**
 * Floating text nameplate configuration displayed above an active pet.
 */
public record HologramDefinition(
  boolean enabled,
  double yOffset,
  @NotNull @Unmodifiable List<String> lines
) {

  /**
   * Creates an immutable copy of the configured hologram display lines.
   */
  public HologramDefinition {
    Objects.requireNonNull(lines, "lines");
    if (!Double.isFinite(yOffset)) throw new IllegalArgumentException("yOffset must be finite");
    lines = List.copyOf(lines);
  }
}
