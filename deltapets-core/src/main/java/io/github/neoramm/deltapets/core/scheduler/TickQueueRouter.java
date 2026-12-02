package io.github.neoramm.deltapets.core.scheduler;

import io.github.neoramm.deltapets.api.scheduler.ScheduledTaskHandle;
import io.github.neoramm.triggerengine.paper.schedule.Lane;
import io.github.neoramm.triggerengine.paper.schedule.QueuedTask;
import io.github.neoramm.triggerengine.paper.schedule.TickQueue;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

final class TickQueueRouter implements RegionTaskRouter {

  private final TickQueue tickQueue;

  private TickQueueRouter(final TickQueue tickQueue) {
    this.tickQueue = tickQueue;
  }

  static @NotNull RegionTaskRouter from(final @NotNull Object candidate) {
    if (!(candidate instanceof final TickQueue queue)) {
      throw new IllegalArgumentException(
        "Expected TickQueue instance but received " + candidate.getClass().getName()
      );
    }
    return new TickQueueRouter(queue);
  }

  @Override
  public @NotNull ScheduledTaskHandle runEntity(
    final @NotNull Entity entity,
    final @NotNull Runnable task,
    final @Nullable Runnable onRetired
  ) {
    return scheduleOneShot(tickQueue.entity(entity), task, onRetired);
  }

  @Override
  public @NotNull ScheduledTaskHandle runLocation(
    final @NotNull Location location,
    final @NotNull Runnable task,
    final @Nullable Runnable onRetired
  ) {
    return scheduleOneShot(tickQueue.location(location), task, onRetired);
  }

  private ScheduledTaskHandle scheduleOneShot(
    final Lane lane,
    final Runnable task,
    final @Nullable Runnable onRetired
  ) {
    final TickQueue.Builder builder = tickQueue.schedule(lane).delay(1L);
    if (onRetired != null) builder.onRetire(onRetired);
    return new QueuedTaskHandle(builder.run(ignored -> task.run()));
  }

  private static final class QueuedTaskHandle implements ScheduledTaskHandle {

    private final QueuedTask task;

    private QueuedTaskHandle(final QueuedTask task) {
      this.task = task;
    }

    @Override
    public void cancel() {
      task.cancel();
    }

    @Override
    public boolean isCancelled() {
      return task.isCancelled();
    }
  }
}
