package io.github.neoramm.deltapets.api.model;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Tier definition controlling pet level caps, stat scaling, and display formatting.
 */
public record PetRarity(
  @NotNull String id,
  @NotNull String displayName,
  @NotNull String miniMessageColor,
  int weightOrder,
  double statMultiplier,
  int maxLevel,
  int petScorePoints
) {

  /**
   * Built-in common rarity tier identifier.
   */
  public static final String COMMON = "COMMON";

  /**
   * Built-in uncommon rarity tier identifier.
   */
  public static final String UNCOMMON = "UNCOMMON";

  /**
   * Built-in rare rarity tier identifier.
   */
  public static final String RARE = "RARE";

  /**
   * Built-in epic rarity tier identifier.
   */
  public static final String EPIC = "EPIC";

  /**
   * Built-in legendary rarity tier identifier.
   */
  public static final String LEGENDARY = "LEGENDARY";

  /**
   * Built-in mythical rarity tier identifier.
   */
  public static final String MYTHICAL = "MYTHICAL";

  /**
   * Built-in divine rarity tier identifier.
   */
  public static final String DIVINE = "DIVINE";

  /**
   * Validates rarity identifiers, non-negative stat scaling, level cap, and score points.
   */
  public PetRarity {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(displayName, "displayName");
    Objects.requireNonNull(miniMessageColor, "miniMessageColor");
    if (id.isBlank()) throw new IllegalArgumentException("id must not be blank");
    if (!Double.isFinite(statMultiplier) || statMultiplier < 0.0) {
      throw new IllegalArgumentException("statMultiplier must be finite and >= 0.0");
    }
    if (maxLevel < 1) throw new IllegalArgumentException("maxLevel must be >= 1");
    if (petScorePoints < 0) throw new IllegalArgumentException("petScorePoints must be >= 0");
  }
}
