package io.github.neoramm.deltapets.core.config;

import org.jetbrains.annotations.NotNull;

/**
 * Predefined message placeholder keys registered into the FastMiniMessage {@code PayloadSchema} at startup.
 */
public enum LangPlaceholder {

  /**
   * Formatted plugin message prefix.
   */
  PREFIX("prefix"),

  /**
   * Target player display or account name.
   */
  PLAYER("player"),

  /**
   * Secondary target player or entity name.
   */
  TARGET("target"),

  /**
   * Pet owner player name.
   */
  OWNER("owner"),

  /**
   * Command or request sender name.
   */
  SENDER("sender"),

  /**
   * Target world name.
   */
  WORLD("world"),

  /**
   * Protected region identifier.
   */
  REGION("region"),

  /**
   * World biome identifier.
   */
  BIOME("biome"),

  /**
   * Network server identifier.
   */
  SERVER("server"),

  /**
   * Language code identifier.
   */
  LANG("lang"),

  /**
   * Locale identifier.
   */
  LOCALE("locale"),

  /**
   * Feature or hook module identifier.
   */
  MODULE("module"),

  /**
   * Permission node string.
   */
  PERMISSION("permission"),

  /**
   * Command label or usage syntax.
   */
  COMMAND("command"),

  /**
   * Configuration or diagnostic property key.
   */
  KEY("key"),

  /**
   * Configuration or diagnostic property value.
   */
  VALUE("value"),

  /**
   * Action failure or despawn reason.
   */
  REASON("reason"),

  /**
   * Validation or diagnostic error summary.
   */
  ERROR("error"),

  /**
   * Current toggle or lifecycle state label.
   */
  STATE("state"),

  /**
   * Operation status description.
   */
  STATUS("status"),

  /**
   * Remaining cooldown duration text.
   */
  COOLDOWN("cooldown"),

  /**
   * Formatted timestamp or elapsed time.
   */
  TIME("time"),

  /**
   * Configured duration text.
   */
  DURATION("duration"),

  /**
   * Remaining timer duration text.
   */
  REMAINING("remaining"),

  /**
   * Current pagination index.
   */
  PAGE("page"),

  /**
   * Total page count.
   */
  MAX_PAGE("max_page"),

  /**
   * Temporary web editor session token.
   */
  TOKEN("token"),

  /**
   * External or web editor URL.
   */
  URL("url"),

  /**
   * Server ticks-per-second diagnostic metric.
   */
  TPS("tps"),

  /**
   * Server milliseconds-per-tick diagnostic metric.
   */
  MSPT("mspt"),

  /**
   * Active or target pet display name.
   */
  PET("pet"),

  /**
   * Pet species identifier.
   */
  PET_ID("pet_id"),

  /**
   * Generic entity, species, or entry identifier.
   */
  ID("id"),

  /**
   * Custom or renamed entity display name.
   */
  NAME("name"),

  /**
   * Formatted pet display name for holograms and menus.
   */
  PET_NAME("pet_name"),

  /**
   * Pet species display name.
   */
  SPECIES("species"),

  /**
   * Pet category identifier.
   */
  CATEGORY("category"),

  /**
   * Pet behavior archetype name.
   */
  ARCHETYPE("archetype"),

  /**
   * Unique pet instance UUID string.
   */
  UUID("uuid"),

  /**
   * Active pet slot index.
   */
  SLOT("slot"),

  /**
   * Maximum unlocked active pet slots.
   */
  MAX_SLOTS("max_slots"),

  /**
   * Number of currently summoned pets.
   */
  ACTIVE_COUNT("active_count"),

  /**
   * Maximum concurrent active slots exposed to placeholders.
   */
  ACTIVE_SLOTS_MAX("active_slots_max"),

  /**
   * Primary active pet name shortcut.
   */
  ACTIVE_NAME("active_name"),

  /**
   * Primary active pet level shortcut.
   */
  ACTIVE_LEVEL("active_level"),

  /**
   * Current owned pet count in storage.
   */
  STORAGE_COUNT("storage_count"),

  /**
   * Maximum pet storage capacity.
   */
  STORAGE_MAX("storage_max"),

  /**
   * Active visual rendering backend name.
   */
  BACKEND("backend"),

  /**
   * Custom model identifier.
   */
  MODEL("model"),

  /**
   * Vanilla entity type name.
   */
  ENTITY("entity"),

  /**
   * Active or unlocked cosmetic skin identifier.
   */
  SKIN("skin"),

  /**
   * Equipped particle trail identifier.
   */
  TRAIL("trail"),

  /**
   * Cosmetic animation style identifier.
   */
  ANIMATION("animation"),

  /**
   * Active trajectory movement mode.
   */
  MOVEMENT_MODE("movement_mode"),

  /**
   * Pet rename input channel name.
   */
  CHANNEL("channel"),

  /**
   * Pet AI behavior mode label.
   */
  BEHAVIOR("behavior"),

  /**
   * Pet combat behavior mode identifier.
   */
  BEHAVIOR_MODE("behavior_mode"),

  /**
   * Signal Stick order identifier.
   */
  SIGNAL("signal"),

  /**
   * Pet hunger value.
   */
  HUNGER("hunger"),

  /**
   * Pet thirst value.
   */
  THIRST("thirst"),

  /**
   * Pet exercise value.
   */
  EXERCISE("exercise"),

  /**
   * Pet happiness value.
   */
  HAPPINESS("happiness"),

  /**
   * Pet mood tier label.
   */
  MOOD("mood"),

  /**
   * Pet food item display name.
   */
  FOOD("food"),

  /**
   * Pet taming progress percentage.
   */
  TAME_PROGRESS("tame_progress"),

  /**
   * Autonomous pet mission name.
   */
  MISSION("mission"),

  /**
   * Count of pets currently on missions.
   */
  MISSION_ACTIVE("mission_active"),

  /**
   * Mission or level milestone reward description.
   */
  REWARD("reward"),

  /**
   * Pet backpack row count.
   */
  ROWS("rows"),

  /**
   * Pet backpack slot capacity.
   */
  CAPACITY("capacity"),

  /**
   * Pet pickup or aura radius.
   */
  RADIUS("radius"),

  /**
   * Item display name or identifier.
   */
  ITEM("item"),

  /**
   * Pet current level.
   */
  LEVEL("level"),

  /**
   * Species base maximum level.
   */
  MAX_LEVEL("max_level"),

  /**
   * Account or prestige raised level cap.
   */
  LEVEL_CAP("level_cap"),

  /**
   * Current accumulated experience.
   */
  XP("xp"),

  /**
   * Experience required for next level.
   */
  REQUIRED_XP("required_xp"),

  /**
   * Formatted MiniMessage experience progress bar.
   */
  XP_PROGRESS_BAR("xp_progress_bar"),

  /**
   * Experience source category name.
   */
  XP_SOURCE("xp_source"),

  /**
   * Percentage value.
   */
  PERCENT("percent"),

  /**
   * Generic completion progress text.
   */
  PROGRESS("progress"),

  /**
   * Pet rarity tier identifier or display name.
   */
  RARITY("rarity"),

  /**
   * Formatted rarity badge text.
   */
  RARITY_BADGE("rarity_badge"),

  /**
   * Pet grade rating from F to SSS.
   */
  GRADE("grade"),

  /**
   * Numeric multiplier granted by pet grade.
   */
  GRADE_MULTIPLIER("grade_multiplier"),

  /**
   * Pet current health value.
   */
  HP("hp"),

  /**
   * Pet maximum health value.
   */
  MAX_HP("max_hp"),

  /**
   * Alias for current health value.
   */
  HEALTH("health"),

  /**
   * Alias for maximum health value.
   */
  MAX_HEALTH("max_health"),

  /**
   * Pet combat attack damage stat.
   */
  DAMAGE("damage"),

  /**
   * Pet combat defense stat.
   */
  DEFENSE("defense"),

  /**
   * Pet movement or attack speed stat.
   */
  SPEED("speed"),

  /**
   * Pet intelligence attribute stat.
   */
  INTELLIGENCE("intelligence"),

  /**
   * Pet strength aspect points.
   */
  STRENGTH("strength"),

  /**
   * Pet vitality aspect points.
   */
  VITALITY("vitality"),

  /**
   * Pet agility aspect points.
   */
  AGILITY("agility"),

  /**
   * Unspent aspect points count.
   */
  ASPECT_POINTS("aspect_points"),

  /**
   * Unspent skilltree points count.
   */
  SKILL_POINTS("skill_points"),

  /**
   * Skilltree node name.
   */
  SKILL("skill"),

  /**
   * Skilltree identifier or name.
   */
  SKILLTREE("skilltree"),

  /**
   * Evolution target species name.
   */
  EVOLUTION("evolution"),

  /**
   * Target pet species identifier for evolution or rules.
   */
  TARGET_PET("target_pet"),

  /**
   * Currency or resource cost to revive a fainted pet.
   */
  REVIVE_COST("revive_cost"),

  /**
   * Duel opponent player name.
   */
  OPPONENT("opponent"),

  /**
   * Duel opponent pet name.
   */
  OPPONENT_PET("opponent_pet"),

  /**
   * Duel winner player name.
   */
  WINNER("winner"),

  /**
   * Duel loser player name.
   */
  LOSER("loser"),

  /**
   * Duel wager amount.
   */
  BET("bet"),

  /**
   * Alias for duel wager amount.
   */
  WAGER("wager"),

  /**
   * Duel arena identifier or name.
   */
  ARENA("arena"),

  /**
   * Player duel Elo rating.
   */
  ELO("elo"),

  /**
   * Duel Elo rating exposed to placeholders.
   */
  DUEL_ELO("duel_elo"),

  /**
   * Total duel wins.
   */
  WINS("wins"),

  /**
   * Duel win count exposed to placeholders.
   */
  DUEL_WINS("duel_wins"),

  /**
   * Total duel losses.
   */
  LOSSES("losses"),

  /**
   * Duel loss count exposed to placeholders.
   */
  DUEL_LOSSES("duel_losses"),

  /**
   * Generic numeric or item quantity.
   */
  AMOUNT("amount"),

  /**
   * Generic item or entity count.
   */
  COUNT("count"),

  /**
   * Purchase price value.
   */
  PRICE("price"),

  /**
   * Temporary pet rental price value.
   */
  RENT_PRICE("rent_price"),

  /**
   * Upgrade, fusion, or withdrawal fee cost.
   */
  COST("cost"),

  /**
   * Currency provider display name.
   */
  CURRENCY("currency"),

  /**
   * Player currency balance.
   */
  BALANCE("balance"),

  /**
   * Player Mystery Dust balance.
   */
  MYSTERY_DUST("mystery_dust"),

  /**
   * Player Soul Power balance.
   */
  SOUL_POWER("soul_power"),

  /**
   * Player Essence currency balance.
   */
  ESSENCE("essence"),

  /**
   * Passive income rate per minute.
   */
  DIVIDEND("dividend"),

  /**
   * Computed stat or trigger bonus value.
   */
  BONUS("bonus"),

  /**
   * Formatted boost multiplier value.
   */
  BOOST("boost"),

  /**
   * Boost category name.
   */
  BOOST_TYPE("boost_type"),

  /**
   * Numeric multiplier value.
   */
  MULTIPLIER("multiplier"),

  /**
   * Mystery box or pet box name.
   */
  BOX("box"),

  /**
   * Gacha egg or tradeable pet egg name.
   */
  EGG("egg"),

  /**
   * Current gacha pity counter.
   */
  PITY("pity"),

  /**
   * Guaranteed gacha pity threshold.
   */
  PITY_MAX("pity_max"),

  /**
   * Probability percentage value.
   */
  CHANCE("chance"),

  /**
   * First parent pet name in breeding or fusion.
   */
  PARENT_A("parent_a"),

  /**
   * Second parent pet name in breeding or fusion.
   */
  PARENT_B("parent_b"),

  /**
   * Resulting offspring pet name.
   */
  OFFSPRING("offspring"),

  /**
   * Loadout preset name.
   */
  PRESET("preset"),

  /**
   * Pet candy item name.
   */
  CANDY("candy"),

  /**
   * Applied candy count on a pet.
   */
  CANDY_USED("candy_used"),

  /**
   * Maximum candy limit on a pet.
   */
  CANDY_CAP("candy_cap"),

  /**
   * Socketed rune name.
   */
  RUNE("rune"),

  /**
   * Consumable scroll name.
   */
  SCROLL("scroll"),

  /**
   * Enhancement upgrade name or level.
   */
  ENHANCEMENT("enhancement"),

  /**
   * Species mastery level.
   */
  MASTERY("mastery"),

  /**
   * Accumulated species mastery experience.
   */
  MASTERY_XP("mastery_xp"),

  /**
   * Pet prestige tier.
   */
  PRESTIGE("prestige"),

  /**
   * Global account upgrade name.
   */
  UPGRADE("upgrade"),

  /**
   * Total collection Pet Score.
   */
  PET_SCORE("pet_score"),

  /**
   * Count of unique unlocked pet species.
   */
  UNLOCKED_UNIQUE("unlocked_unique"),

  /**
   * Total registered pet species count.
   */
  TOTAL_SPECIES("total_species"),

  /**
   * Equipped held pet item name.
   */
  HELD_ITEM("held_item"),

  /**
   * Auto-Pet rule name or trigger description.
   */
  RULE("rule"),

  /**
   * Auto-Pet rule priority index.
   */
  PRIORITY("priority"),

  /**
   * Remaining Pet Sitter upgrade duration.
   */
  KAT_TIME("kat_time"),

  /**
   * Level-based Pet Sitter time discount percentage.
   */
  KAT_DISCOUNT("kat_discount");

  private final String key;

  LangPlaceholder(final String key) {
    this.key = key;
  }

  /**
   * Returns the lowercase MiniMessage tag name registered for this placeholder.
   */
  public @NotNull String key() {
    return key;
  }
}
