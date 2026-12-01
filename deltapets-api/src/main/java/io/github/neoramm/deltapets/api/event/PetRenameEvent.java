package io.github.neoramm.deltapets.api.event;

import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.model.PetRenameChannel;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Cancellable event fired when a player renames an active pet, allowing listeners to adjust the target name.
 */
public final class PetRenameEvent extends DeltaPetEvent implements Cancellable {

  private static final HandlerList HANDLERS = new HandlerList();

  private final Player player;
  private final ActivePet pet;
  private final PetRenameChannel channel;
  private @Nullable String newName;
  private boolean cancelled;

  /**
   * Creates a rename event for the player, active pet, input channel, and proposed name.
   */
  public PetRenameEvent(
    final @NotNull Player player,
    final @NotNull ActivePet pet,
    final @NotNull PetRenameChannel channel,
    final @Nullable String newName
  ) {
    this.player = Objects.requireNonNull(player, "player");
    this.pet = Objects.requireNonNull(pet, "pet");
    this.channel = Objects.requireNonNull(channel, "channel");
    this.newName = newName;
  }

  /**
   * Returns the player renaming the pet.
   */
  public @NotNull Player player() {
    return player;
  }

  /**
   * Returns the active pet being renamed.
   */
  public @NotNull ActivePet pet() {
    return pet;
  }

  /**
   * Returns the input mechanism used to submit the new name.
   */
  public @NotNull PetRenameChannel channel() {
    return channel;
  }

  /**
   * Returns the proposed custom name, or {@code null} to clear the custom name.
   */
  public @Nullable String newName() {
    return newName;
  }

  /**
   * Overrides the proposed custom name before it is applied to the pet.
   */
  public void newName(final @Nullable String newName) {
    this.newName = newName;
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
