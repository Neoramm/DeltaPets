package io.github.neoramm.deltapets.api.model;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.Objects;
import java.util.Set;

/**
 * Movement, mounting, and world interaction parameters for a pet species.
 */
public record PhysicsDefinition(
  @NotNull PetMovementMode defaultMovementMode,
  @NotNull @Unmodifiable Set<PetMovementMode> allowedMovementModes,
  double hoverHeight,
  double followDistance,
  double teleportDistance,
  boolean mountable,
  boolean flyingMount,
  double walkSpeed,
  double flySpeed,
  double jumpStrength,
  boolean hatAllowed,
  boolean flipAllowed,
  boolean silent,
  boolean glow
) {

  /**
   * Validates movement bounds, non-negative speeds, and snapshots the allowed movement modes.
   */
  public PhysicsDefinition {
    Objects.requireNonNull(defaultMovementMode, "defaultMovementMode");
    Objects.requireNonNull(allowedMovementModes, "allowedMovementModes");
    if (!Double.isFinite(hoverHeight)) throw new IllegalArgumentException("hoverHeight must be finite");
    if (!Double.isFinite(followDistance) || followDistance < 0.0) {
      throw new IllegalArgumentException("followDistance must be finite and >= 0.0");
    }
    if (!Double.isFinite(teleportDistance) || teleportDistance < 0.0) {
      throw new IllegalArgumentException("teleportDistance must be finite and >= 0.0");
    }
    if (!Double.isFinite(walkSpeed) || walkSpeed < 0.0) {
      throw new IllegalArgumentException("walkSpeed must be finite and >= 0.0");
    }
    if (!Double.isFinite(flySpeed) || flySpeed < 0.0) {
      throw new IllegalArgumentException("flySpeed must be finite and >= 0.0");
    }
    if (!Double.isFinite(jumpStrength) || jumpStrength < 0.0) {
      throw new IllegalArgumentException("jumpStrength must be finite and >= 0.0");
    }
    allowedMovementModes = Set.copyOf(allowedMovementModes);
  }
}
