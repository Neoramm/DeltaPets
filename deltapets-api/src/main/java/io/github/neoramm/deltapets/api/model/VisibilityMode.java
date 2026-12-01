package io.github.neoramm.deltapets.api.model;

/**
 * Audience scope controlling which players can see an active pet.
 */
public enum VisibilityMode {
  /**
   * Visible to all nearby players unless hidden by viewer preferences.
   */
  PUBLIC,
  /**
   * Visible only to the owner and members of their party or team.
   */
  PARTY_ONLY,
  /**
   * Visible exclusively to the owning player.
   */
  OWNER_ONLY
}
