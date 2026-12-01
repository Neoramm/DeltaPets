package io.github.neoramm.deltapets.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.UUID;

/**
 * Cancellable event fired before an auto-pet rule equips a pet or preset for a player.
 */
public final class PetAutoEquipEvent extends DeltaPetEvent implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();

  private final Player player;
  private final String ruleId;
  private final @Nullable UUID targetPetUuid;
  private final @Nullable String targetPresetId;
  private boolean cancelled;

  /**
   * Creates an auto-equip event for the specified player, matching rule, and target pet or preset.
   */
  public PetAutoEquipEvent(
    final @NotNull Player player,
    final @NotNull String ruleId,
    final @Nullable UUID targetPetUuid,
    final @Nullable String targetPresetId
  ) {
    this.player = Objects.requireNonNull(player, "player");
    this.ruleId = Objects.requireNonNull(ruleId, "ruleId");
    if (ruleId.isBlank()) throw new IllegalArgumentException("ruleId must not be blank");
    this.targetPetUuid = targetPetUuid;
    this.targetPresetId = targetPresetId;
  }

  /**
   * Returns the player whose auto-pet rule triggered.
   */
  public @NotNull Player player() {
    return player;
  }

  /**
   * Returns the identifier of the auto-pet rule that triggered.
   */
  public @NotNull String ruleId() {
    return ruleId;
  }

  /**
   * Returns the target pet UUID to equip, or {@code null} if a preset is selected instead.
   */
  public @Nullable UUID targetPetUuid() {
    return targetPetUuid;
  }

  /**
   * Returns the target preset identifier to equip, or {@code null} if a single pet is selected.
   */
  public @Nullable String targetPresetId() {
    return targetPresetId;
  }

  @Override
  public boolean isCancelled() {
    return cancelled;
  }

  @Override
  public void setCancelled(final boolean cancel) {
    this.cancelled = cancel;
  }

  @Override
  public @NotNull HandlerList getHandlers() {
    return HANDLERS;
  }

  /**
   * Returns the shared Bukkit handler list for this event type.
   */
  public static @NotNull HandlerList getHandlerList() {
    return HANDLERS;
  }
}
