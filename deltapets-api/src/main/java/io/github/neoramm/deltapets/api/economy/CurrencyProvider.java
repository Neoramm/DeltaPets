package io.github.neoramm.deltapets.api.economy;

import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Economy backend adapter supporting balance queries and asynchronous currency transactions.
 */
public interface CurrencyProvider {

  /**
   * Returns the unique identifier of this currency backend.
   */
  @NotNull String id();

  /**
   * Retrieves the current balance held by the specified player.
   */
  double balance(final @NotNull UUID playerUuid);

  /**
   * Checks whether the player holds at least the requested currency amount.
   */
  boolean has(final @NotNull UUID playerUuid, final double amount);

  /**
   * Asynchronously deducts {@code amount} from the player's balance, completing with {@code true} on success.
   */
  @NotNull CompletableFuture<Boolean> withdraw(final @NotNull UUID playerUuid, final double amount);

  /**
   * Asynchronously credits {@code amount} to the player's balance, completing with {@code true} on success.
   */
  @NotNull CompletableFuture<Boolean> deposit(final @NotNull UUID playerUuid, final double amount);

  /**
   * Formats a currency amount into a human-readable display string for UI and messages.
   */
  @NotNull String format(final double amount);
}
