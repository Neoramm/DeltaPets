package io.github.neoramm.deltapets.api.event;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Cancellable event fired when a player attempts to capture a wild entity as a pet.
 */
public final class PetCaptureAttemptEvent extends DeltaPetEvent implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();

  private final Player player;
  private final Entity targetEntity;
  private final String speciesId;
  private double captureChance;
  private boolean cancelled;

  /**
   * Creates a capture attempt event for the player, wild target entity, species, and success chance.
   */
  public PetCaptureAttemptEvent(
    final @NotNull Player player,
    final @NotNull Entity targetEntity,
    final @NotNull String speciesId,
    final double captureChance
  ) {
    this.player = Objects.requireNonNull(player, "player");
    this.targetEntity = Objects.requireNonNull(targetEntity, "targetEntity");
    this.speciesId = Objects.requireNonNull(speciesId, "speciesId");
    if (speciesId.isBlank()) throw new IllegalArgumentException("speciesId must not be blank");
    if (!Double.isFinite(captureChance) || captureChance < 0.0) {
      throw new IllegalArgumentException("captureChance must be finite and >= 0.0");
    }
    this.captureChance = captureChance;
  }

  /**
   * Returns the player attempting the wild capture.
   */
  public @NotNull Player player() {
    return player;
  }

  /**
   * Returns the wild world entity being targeted for capture.
   */
  public @NotNull Entity targetEntity() {
    return targetEntity;
  }

  /**
   * Returns the identifier of the pet species granted upon successful capture.
   */
  public @NotNull String speciesId() {
    return speciesId;
  }

  /**
   * Returns the current probability weight or chance for capture success.
   */
  public double captureChance() {
    return captureChance;
  }

  /**
   * Overrides the capture success probability before the capture roll is evaluated.
   */
  public void captureChance(final double captureChance) {
    if (!Double.isFinite(captureChance) || captureChance < 0.0) {
      throw new IllegalArgumentException("captureChance must be finite and >= 0.0");
    }
    this.captureChance = captureChance;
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
