package io.github.neoramm.deltapets.api.scheduler;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Region-aware task scheduling abstraction supporting Paper and Folia execution contexts.
 */
public interface SchedulerAdapter {

  /**
   * Returns {@code true} when backed by Folia's regionized multi-threaded server runtime.
   */
  default boolean isFolia() {
    return false;
  }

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
   * Schedules a task bound to {@code entity}'s region, invoking {@code onRetired} if the entity retires first.
   */
  default @NotNull ScheduledTaskHandle runEntity(
    final @NotNull Entity entity,
    final @NotNull Runnable task,
    final @Nullable Runnable onRetired
  ) {
    return runEntity(entity, task);
  }

  /**
   * Schedules a repeating task bound to the region currently owning {@code entity}.
   */
  default @NotNull ScheduledTaskHandle runEntityTimer(
    final @NotNull Entity entity,
    final @NotNull Runnable task,
    final long delayTicks,
    final long periodTicks
  ) {
    return runEntityTimer(entity, task, delayTicks, periodTicks, null);
  }

  /**
   * Schedules a repeating task bound to {@code entity}'s region with an optional retirement callback.
   */
  default @NotNull ScheduledTaskHandle runEntityTimer(
    final @NotNull Entity entity,
    final @NotNull Runnable task,
    final long delayTicks,
    final long periodTicks,
    final @Nullable Runnable onRetired
  ) {
    Objects.requireNonNull(entity, "entity");
    Objects.requireNonNull(task, "task");
    if (isFolia()) return runGlobalTimer(() -> runEntity(entity, task, onRetired), delayTicks, periodTicks);
    return runGlobalTimer(task, delayTicks, periodTicks);
  }

  /**
   * Schedules a task bound to the region owning {@code location}.
   */
  @NotNull ScheduledTaskHandle runLocation(final @NotNull Location location, final @NotNull Runnable task);

  /**
   * Schedules a task bound to {@code location}'s region, invoking {@code onRetired} if the task retires first.
   */
  default @NotNull ScheduledTaskHandle runLocation(
    final @NotNull Location location,
    final @NotNull Runnable task,
    final @Nullable Runnable onRetired
  ) {
    return runLocation(location, task);
  }

  /**
   * Checks whether the current executing thread owns the region containing {@code location}.
   */
  boolean isOwnedByCurrentRegion(final @NotNull Location location);
}
