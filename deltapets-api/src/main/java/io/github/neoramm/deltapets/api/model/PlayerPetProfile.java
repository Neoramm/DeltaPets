package io.github.neoramm.deltapets.api.model;

import io.github.neoramm.deltapets.api.extension.ExtensionHolder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnmodifiableView;

import java.util.List;
import java.util.UUID;

/**
 * Player pet profile holding user preferences, active summons, and owned pet snapshots.
 */
public interface PlayerPetProfile extends ExtensionHolder {

  /**
   * Returns the unique identifier of the player owning this profile.
   */
  @NotNull UUID playerUuid();

  /**
   * Returns the player's preferred locale code for pet messages and menus.
   */
  @NotNull String language();

  /**
   * Updates the player's preferred locale code for pet messages and menus.
   */
  void language(final @NotNull String language);

  /**
   * Checks whether the player has chosen to hide pets owned by other players.
   */
  boolean isHideOthers();

  /**
   * Sets whether pets belonging to other players should be hidden from this player.
   */
  void hideOthers(final boolean hideOthers);

  /**
   * Checks whether reduced particle and animation motion is enabled for this player.
   */
  boolean isReduceMotion();

  /**
   * Sets whether reduced motion preferences apply when rendering pet effects to this player.
   */
  void reduceMotion(final boolean reduceMotion);

  /**
   * Returns the maximum number of pets the player may summon concurrently.
   */
  int maxActiveSlots();

  /**
   * Returns an unmodifiable view of the player's currently summoned pets.
   */
  @NotNull
  @UnmodifiableView
  List<ActivePet> activePets();

  /**
   * Returns the active pet occupying {@code slot}, or {@code null} if the slot is empty.
   */
  @Nullable ActivePet activePetInSlot(final int slot);

  /**
   * Returns an unmodifiable view of snapshots for every pet owned by the player.
   */
  @NotNull
  @UnmodifiableView
  List<PetSnapshot> ownedPets();

  /**
   * Finds the owned pet snapshot matching {@code petUuid}, or returns {@code null} if absent.
   */
  @Nullable PetSnapshot findOwnedPet(final @NotNull UUID petUuid);
}
