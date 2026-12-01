package io.github.neoramm.deltapets.api.scheduler;

/**
 * Cancellable handle representing a task scheduled through a {@link SchedulerAdapter}.
 */
public interface ScheduledTaskHandle {

  /**
   * Cancels further execution of the scheduled task.
   */
  void cancel();

  /**
   * Checks whether this scheduled task has already been cancelled.
   */
  boolean isCancelled();
}
