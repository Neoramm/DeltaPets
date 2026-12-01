package io.github.neoramm.deltapets.api.render;

import io.github.neoramm.deltapets.api.model.SkinDefinition;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Live world representation controller managing spawning, transforms, visibility, and mounting for a pet.
 */
public interface PetRenderer {

  /**
   * Returns the identifier of the rendering backend backing this renderer instance.
   */
  @NotNull String backendId();

  /**
   * Spawns the pet's visual representation in the given world at the initial pose.
   */
  void spawn(
    final @NotNull String worldName,
    final double x,
    final double y,
    final double z,
    final float yaw,
    final float pitch
  );

  /**
   * Removes the pet's visual representation from all viewers and releases render resources.
   */
  void despawn();

  /**
   * Updates the rendered position, orientation, and movement state of the spawned pet.
   */
  void updateTransform(
    final @NotNull String worldName,
    final double x,
    final double y,
    final double z,
    final float yaw,
    final float pitch,
    final boolean moving
  );

  /**
   * Makes the rendered pet visible to the specified viewer.
   */
  void showTo(final @NotNull UUID viewerUuid);

  /**
   * Hides the rendered pet from the specified viewer.
   */
  void hideFrom(final @NotNull UUID viewerUuid);

  /**
   * Checks whether the rendered pet is currently visible to the specified viewer.
   */
  boolean isVisibleTo(final @NotNull UUID viewerUuid);

  /**
   * Applies a cosmetic skin override to the active pet representation.
   */
  void applySkin(final @NotNull SkinDefinition skin);

  /**
   * Synchronizes visual entity flags such as inverted orientation, glow, silence, and sitting pose.
   */
  void updateState(final boolean flipped, final boolean glow, final boolean silent, final boolean sitting);

  /**
   * Mounts the specified player as a passenger on the designated seat index, returning {@code true} on success.
   */
  boolean mountPassenger(final @NotNull UUID passengerUuid, final int seatIndex);

  /**
   * Dismounts the specified passenger from the rendered pet.
   */
  void dismountPassenger(final @NotNull UUID passengerUuid);

  /**
   * Returns the underlying numeric entity ID, or {@code -1} when the backend does not expose a single ID.
   */
  int entityId();
}
