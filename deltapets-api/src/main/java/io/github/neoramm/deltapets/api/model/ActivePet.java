package io.github.neoramm.deltapets.api.model;

import io.github.neoramm.deltapets.api.extension.ExtensionHolder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Live runtime handle representing a summoned pet instance owned by a player.
 */
public interface ActivePet extends ExtensionHolder {

  /**
   * Returns the persistent unique identifier of this pet instance.
   */
  @NotNull UUID uuid();

  /**
   * Returns the unique identifier of the player who owns this pet.
   */
  @NotNull UUID ownerUuid();

  /**
   * Returns the species catalog definition for this active pet.
   */
  @NotNull PetSpecies species();

  /**
   * Returns the gameplay archetype governing this pet's active mechanics.
   */
  @NotNull PetArchetype archetype();

  /**
   * Returns the player-assigned custom name, or {@code null} if the pet uses its default name.
   */
  @Nullable String customName();

  /**
   * Updates or clears the pet's custom display name.
   */
  void rename(final @Nullable String customName);

  /**
   * Resolves the effective display name, falling back to the species name when unrenamed.
   */
  @NotNull String displayName();

  /**
   * Returns the identifier of the currently equipped cosmetic skin, or {@code null} if using default.
   */
  @Nullable String activeSkin();

  /**
   * Applies or clears the active cosmetic skin identifier for this pet.
   */
  void activeSkin(final @Nullable String skinId);

  /**
   * Returns the active summon slot index occupied by this pet.
   */
  int activeSlot();

  /**
   * Returns the spatial movement mode currently used to follow the owner.
   */
  @NotNull PetMovementMode movementMode();

  /**
   * Sets the spatial movement mode used by this pet while following its owner.
   */
  void movementMode(final @NotNull PetMovementMode mode);

  /**
   * Checks whether the owner or a passenger is currently riding this pet.
   */
  boolean isMounted();

  /**
   * Checks whether the pet is currently held in a stationary sitting pose.
   */
  boolean isSitting();

  /**
   * Toggles whether the pet remains seated in place instead of following.
   */
  void sitting(final boolean sitting);

  /**
   * Checks whether the pet is currently roaming autonomously around its anchor point.
   */
  boolean isRoaming();

  /**
   * Checks whether the pet is currently hidden from world rendering.
   */
  boolean isHidden();

  /**
   * Checks whether the pet's visual model is rendered upside down.
   */
  boolean isFlipped();

  /**
   * Sets whether the pet's visual representation is flipped upside down.
   */
  void flipped(final boolean flipped);

  /**
   * Checks whether the pet suppresses entity sound effects.
   */
  boolean isSilent();

  /**
   * Checks whether the pet displays a glowing outline effect.
   */
  boolean isGlowing();

  /**
   * Captures an immutable snapshot of this pet's current persistent state.
   */
  @NotNull PetSnapshot snapshot();
}
