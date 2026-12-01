package io.github.neoramm.deltapets.api.integration;

import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Resolver translating namespaced external item identifiers into Bukkit item stacks.
 */
public interface CustomItemResolver {

  /**
   * Returns the unique identifier of this custom item integration.
   */
  @NotNull String id();

  /**
   * Checks whether this resolver recognizes the given namespaced item identifier.
   */
  boolean supports(final @NotNull String namespacedId);

  /**
   * Resolves a namespaced item identifier into an {@link ItemStack}, or {@code null} if unknown.
   */
  @Nullable ItemStack resolveItem(final @NotNull String namespacedId);
}
