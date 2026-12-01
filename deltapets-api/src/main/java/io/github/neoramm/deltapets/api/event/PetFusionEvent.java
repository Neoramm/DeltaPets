package io.github.neoramm.deltapets.api.event;

import io.github.neoramm.deltapets.api.model.PetGrade;
import io.github.neoramm.deltapets.api.model.PetSnapshot;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.util.List;
import java.util.Objects;

/**
 * Cancellable event fired before a player fuses sacrificed pets into a primary pet upgrade.
 */
public final class PetFusionEvent extends DeltaPetEvent implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();

  private final Player player;
  private final PetSnapshot primaryPet;
  private final List<PetSnapshot> sacrificedPets;
  private final String targetRarityId;
  private final @Nullable PetGrade targetGrade;
  private boolean cancelled;

  /**
   * Creates a fusion event for the player, primary pet, sacrificed pets, and resulting tier.
   */
  public PetFusionEvent(
    final @NotNull Player player,
    final @NotNull PetSnapshot primaryPet,
    final @NotNull List<PetSnapshot> sacrificedPets,
    final @NotNull String targetRarityId,
    final @Nullable PetGrade targetGrade
  ) {
    this.player = Objects.requireNonNull(player, "player");
    this.primaryPet = Objects.requireNonNull(primaryPet, "primaryPet");
    this.sacrificedPets = List.copyOf(Objects.requireNonNull(sacrificedPets, "sacrificedPets"));
    this.targetRarityId = Objects.requireNonNull(targetRarityId, "targetRarityId");
    if (targetRarityId.isBlank()) throw new IllegalArgumentException("targetRarityId must not be blank");
    this.targetGrade = targetGrade;
  }

  /**
   * Returns the player performing the pet fusion.
   */
  public @NotNull Player player() {
    return player;
  }

  /**
   * Returns the primary pet being upgraded through fusion.
   */
  public @NotNull PetSnapshot primaryPet() {
    return primaryPet;
  }

  /**
   * Returns an unmodifiable list of pet snapshots consumed as fusion material.
   */
  public @NotNull @Unmodifiable List<PetSnapshot> sacrificedPets() {
    return sacrificedPets;
  }

  /**
   * Returns the resulting rarity tier identifier for the upgraded pet.
   */
  public @NotNull String targetRarityId() {
    return targetRarityId;
  }

  /**
   * Returns the resulting quality grade for the upgraded pet, or {@code null} if unchanged.
   */
  public @Nullable PetGrade targetGrade() {
    return targetGrade;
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
