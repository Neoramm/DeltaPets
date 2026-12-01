package io.github.neoramm.deltapets.api.model;

/**
 * Gameplay activity or consumable source that grants experience points to a pet.
 */
public enum XpSourceType {
  /**
   * Experience awarded from melee weapon or unarmed attacks.
   */
  MELEE_DAMAGE,
  /**
   * Experience awarded from bow or ranged projectile hits.
   */
  BOW_DAMAGE,
  /**
   * Experience awarded from magical attacks or abilities.
   */
  MAGIC_DAMAGE,
  /**
   * Experience awarded upon slaying hostile or passive mobs.
   */
  MOB_KILL,
  /**
   * Experience awarded from breaking blocks in the world.
   */
  BLOCK_BREAK,
  /**
   * Experience awarded specifically from mining ore blocks.
   */
  MINE_ORE,
  /**
   * Experience awarded upon catching fish or treasure.
   */
  FISH_CATCH,
  /**
   * Experience awarded from harvesting mature crops.
   */
  FARM_HARVEST,
  /**
   * Experience awarded from chopping logs or trees.
   */
  WOODCUTTING,
  /**
   * Experience awarded periodically while swimming.
   */
  SWIMMING,
  /**
   * Experience awarded periodically while walking or sprinting.
   */
  WALKING,
  /**
   * Experience granted passively over active summon ticks.
   */
  PASSIVE_TICK,
  /**
   * Experience granted by feeding pet food items.
   */
  PET_FOOD,
  /**
   * Experience granted by consuming pet candy items.
   */
  PET_CANDY,
  /**
   * Experience rewarded upon completing an off-field pet mission.
   */
  PET_MISSION,
  /**
   * Experience rewarded upon winning a pet duel match.
   */
  PET_DUEL_WIN
}
