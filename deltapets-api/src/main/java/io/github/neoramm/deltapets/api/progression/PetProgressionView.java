package io.github.neoramm.deltapets.api.progression;

import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.PetRarity;
import io.github.neoramm.deltapets.api.model.XpSourceType;
import org.jetbrains.annotations.NotNull;

/**
 * Read-and-grant progression facade for inspecting pet level, experience, rarity, and awarding XP.
 */
public interface PetProgressionView {

  /**
   * Returns the pet's current progression level.
   */
  int level(final @NotNull ActivePet pet);

  /**
   * Returns the pet's accumulated experience points toward the next level.
   */
  double xp(final @NotNull ActivePet pet);

  /**
   * Returns the experience threshold required for the pet to advance to the next level.
   */
  double requiredXp(final @NotNull ActivePet pet);

  /**
   * Returns the pet's resolved rarity tier.
   */
  @NotNull PetRarity rarity(final @NotNull ActivePet pet);

  /**
   * Grants {@code amount} experience points from {@code source} to the active pet.
   */
  void addExp(final @NotNull ActivePet pet, final double amount, final @NotNull XpSourceType source);
}
