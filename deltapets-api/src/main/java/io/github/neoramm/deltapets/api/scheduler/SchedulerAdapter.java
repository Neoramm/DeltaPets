package io.github.neoramm.deltapets.api.scheduler;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.NotNull;

/**
 * Region-aware task scheduling abstraction supporting Paper and Folia execution contexts.
 */
public interface SchedulerAdapter {

  /**
   * Schedules a task for immediate execution on the global server region.
   */
  @NotNull ScheduledTaskHandle runGlobal(final @NotNull Runnable task);

  /**
   * Schedules a one-shot task on the global server region after {@code delayTicks}.
   */
  @NotNull ScheduledTaskHandle runGlobalLater(final @NotNull Runnable task, final long delayTicks);

  /**
   * Schedules a repeating task on the global server region with an initial delay and tick period.
   */
  @NotNull ScheduledTaskHandle runGlobalTimer(
    final @NotNull Runnable task,
    final long delayTicks,
    final long periodTicks
  );

  /**
   * Schedules a task for asynchronous off-thread execution.
   */
  @NotNull ScheduledTaskHandle runAsync(final @NotNull Runnable task);

  /**
   * Schedules a one-shot asynchronous task after {@code delayMillis}.
   */
  @NotNull ScheduledTaskHandle runAsyncLater(final @NotNull Runnable task, final long delayMillis);

  /**
   * Schedules a repeating asynchronous task with an initial delay and period in milliseconds.
   */
  @NotNull ScheduledTaskHandle runAsyncTimer(
    final @NotNull Runnable task,
    final long delayMillis,
    final long periodMillis
  );

  /**
   * Schedules a task bound to the region currently owning {@code entity}.
   */
  @NotNull ScheduledTaskHandle runEntity(final @NotNull Entity entity, final @NotNull Runnable task);

  /**
   * Schedules a task bound to the region owning {@code location}.
   */
  @NotNull ScheduledTaskHandle runLocation(final @NotNull Location location, final @NotNull Runnable task);

  /**
   * Checks whether the current executing thread owns the region containing {@code location}.
   */
  boolean isOwnedByCurrentRegion(final @NotNull Location location);
}
