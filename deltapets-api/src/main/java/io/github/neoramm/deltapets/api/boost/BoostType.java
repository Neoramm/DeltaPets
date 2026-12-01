package io.github.neoramm.deltapets.api.boost;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Strongly typed identifier for an economy, stat, or progression multiplier category.
 */
public record BoostType(@NotNull String id) {

  /**
   * Multiplier category applied to currency or money earnings.
   */
  public static final BoostType MONEY = new BoostType("money");

  /**
   * Multiplier category applied to token earnings.
   */
  public static final BoostType TOKENS = new BoostType("tokens");

  /**
   * Multiplier category applied to essence earnings.
   */
  public static final BoostType ESSENCE = new BoostType("essence");

  /**
   * Multiplier category applied to gem earnings.
   */
  public static final BoostType GEMS = new BoostType("gems");

  /**
   * Multiplier category applied to vanilla or RPG player experience gains.
   */
  public static final BoostType PLAYER_XP = new BoostType("player_xp");

  /**
   * Multiplier category applied to external skill plugin experience gains.
   */
  public static final BoostType SKILL_XP = new BoostType("skill_xp");

  /**
   * Multiplier category applied to pet experience gains.
   */
  public static final BoostType PET_XP = new BoostType("pet_xp");

  /**
   * Multiplier category applied to outgoing combat damage.
   */
  public static final BoostType DAMAGE = new BoostType("damage");

  /**
   * Multiplier category applied to incoming damage mitigation or defense.
   */
  public static final BoostType DEFENSE = new BoostType("defense");

  /**
   * Multiplier category applied to luck-based drop or proc rolls.
   */
  public static final BoostType LUCK = new BoostType("luck");

  /**
   * Multiplier category applied to rare loot discovery chance.
   */
  public static final BoostType MAGIC_FIND = new BoostType("magic_find");

  /**
   * Multiplier category applied to custom enchantment activation chance.
   */
  public static final BoostType ENCHANT_PROC = new BoostType("enchant_proc");

  /**
   * Multiplier category applied to pet candy drop discovery chance.
   */
  public static final BoostType CANDY_FIND = new BoostType("candy_find");

  /**
   * Validates that the boost type identifier is non-null and non-blank.
   */
  public BoostType {
    Objects.requireNonNull(id, "id");
    if (id.isBlank()) throw new IllegalArgumentException("id must not be blank");
  }
}
