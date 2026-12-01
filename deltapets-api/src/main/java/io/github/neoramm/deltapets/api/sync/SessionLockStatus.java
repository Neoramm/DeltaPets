package io.github.neoramm.deltapets.api.sync;

/**
 * Optimistic cross-server lock state used to prevent pet duplication during proxy transfers.
 */
public enum SessionLockStatus {
  /**
   * Player session data is free to be claimed by any backend server.
   */
  UNLOCKED,
  /**
   * Player session data is actively held by a running backend server.
   */
  LOCKED,
  /**
   * Player session data is mid-handoff to a target server across the proxy.
   */
  TRANSFERRING,
  /**
   * Previous session lock timed out and may be safely reclaimed.
   */
  EXPIRED
}
