package io.github.neoramm.deltapets.core.scheduler;

import io.github.neoramm.deltapets.api.scheduler.ScheduledTaskHandle;
import io.github.neoramm.deltapets.api.scheduler.SchedulerAdapter;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Paper and Folia implementation of {@link SchedulerAdapter} with optional {@code TickQueue} routing.
 */
public final class CoreSchedulerAdapter implements SchedulerAdapter {

  private static final ScheduledTaskHandle CANCELLED_NOOP_HANDLE = new ScheduledTaskHandle() {
    @Override
    public void cancel() {
    }

    @Override
    public boolean isCancelled() {
      return true;
    }
  };

  private final Plugin plugin;
  private final Server server;
  private final PaperFoliaDetector detector;
  private volatile @Nullable RegionTaskRouter tickQueueRouter;

  /**
   * Creates a scheduler adapter detecting Paper or Folia capabilities from the owning plugin server.
   */
  public CoreSchedulerAdapter(final @NotNull Plugin plugin) {
    this(plugin, PaperFoliaDetector.detect(Objects.requireNonNull(plugin, "plugin").getServer()));
  }

  /**
   * Creates a scheduler adapter with explicit runtime capability flags.
   */
  public CoreSchedulerAdapter(final @NotNull Plugin plugin, final @NotNull PaperFoliaDetector detector) {
    this.plugin = Objects.requireNonNull(plugin, "plugin");
    this.server = Objects.requireNonNull(plugin.getServer(), "plugin.getServer()");
    this.detector = Objects.requireNonNull(detector, "detector");
  }

  /**
   * Returns the runtime scheduler capability detector used by this adapter.
   */
  public @NotNull PaperFoliaDetector detector() {
    return detector;
  }

  /**
   * Attaches an active {@code TickQueue} instance to route entity and region tasks, or detaches when {@code null}.
   */
  public void attachTickQueue(final @Nullable Object tickQueue) {
    this.tickQueueRouter = tickQueue == null ? null : TickQueueRouter.from(tickQueue);
  }

  /**
   * Detaches any active {@code TickQueue} router so tasks dispatch directly through Paper or Folia schedulers.
   */
  public void detachTickQueue() {
    this.tickQueueRouter = null;
  }

  /**
   * Indicates whether entity and location tasks are currently routed through an attached {@code TickQueue}.
   */
  public boolean isTickQueueAttached() {
    return tickQueueRouter != null;
  }

  @Override
  public boolean isFolia() {
    return detector.isFolia();
  }

  /**
   * Resolves an online player through the server bound to this scheduler adapter.
   */
  public @Nullable Player findPlayer(final @NotNull UUID playerUuid) {
    Objects.requireNonNull(playerUuid, "playerUuid");
    return server.getPlayer(playerUuid);
  }

  @Override
  public @NotNull ScheduledTaskHandle runGlobal(final @NotNull Runnable task) {
    Objects.requireNonNull(task, "task");
    if (detector.supportsThreadedRegionSchedulers()) {
      return wrapPaperTask(server.getGlobalRegionScheduler().run(plugin, ignored -> task.run()));
    }
    return wrapBukkitTask(server.getScheduler().runTask(plugin, task));
  }

  @Override
  public @NotNull ScheduledTaskHandle runGlobalLater(final @NotNull Runnable task, final long delayTicks) {
    Objects.requireNonNull(task, "task");
    if (delayTicks < 0L) throw new IllegalArgumentException("delayTicks must be >= 0");
    final long effectiveDelay = Math.max(1L, delayTicks);
    if (detector.supportsThreadedRegionSchedulers()) {
      return wrapPaperTask(
        server.getGlobalRegionScheduler().runDelayed(plugin, ignored -> task.run(), effectiveDelay)
      );
    }
    return wrapBukkitTask(server.getScheduler().runTaskLater(plugin, task, effectiveDelay));
  }

  @Override
  public @NotNull ScheduledTaskHandle runGlobalTimer(
    final @NotNull Runnable task,
    final long delayTicks,
    final long periodTicks
  ) {
    Objects.requireNonNull(task, "task");
    if (delayTicks < 0L) throw new IllegalArgumentException("delayTicks must be >= 0");
    if (periodTicks <= 0L) throw new IllegalArgumentException("periodTicks must be > 0");
    final long effectiveDelay = Math.max(1L, delayTicks);
    if (detector.supportsThreadedRegionSchedulers()) {
      return wrapPaperTask(
        server.getGlobalRegionScheduler().runAtFixedRate(
          plugin,
          ignored -> task.run(),
          effectiveDelay,
          periodTicks
        )
      );
    }
    return wrapBukkitTask(server.getScheduler().runTaskTimer(plugin, task, effectiveDelay, periodTicks));
  }

  @Override
  public @NotNull ScheduledTaskHandle runAsync(final @NotNull Runnable task) {
    Objects.requireNonNull(task, "task");
    if (detector.supportsThreadedRegionSchedulers()) {
      return wrapPaperTask(server.getAsyncScheduler().runNow(plugin, ignored -> task.run()));
    }
    return wrapBukkitTask(server.getScheduler().runTaskAsynchronously(plugin, task));
  }

  @Override
  public @NotNull ScheduledTaskHandle runAsyncLater(final @NotNull Runnable task, final long delayMillis) {
    Objects.requireNonNull(task, "task");
    if (delayMillis < 0L) throw new IllegalArgumentException("delayMillis must be >= 0");
    if (detector.supportsThreadedRegionSchedulers()) {
      return wrapPaperTask(
        server.getAsyncScheduler().runDelayed(
          plugin,
          ignored -> task.run(),
          delayMillis,
          TimeUnit.MILLISECONDS
        )
      );
    }
    return wrapBukkitTask(
      server.getScheduler().runTaskLaterAsynchronously(plugin, task, millisToTicks(delayMillis))
    );
  }

  @Override
  public @NotNull ScheduledTaskHandle runAsyncTimer(
    final @NotNull Runnable task,
    final long delayMillis,
    final long periodMillis
  ) {
    Objects.requireNonNull(task, "task");
    if (delayMillis < 0L) throw new IllegalArgumentException("delayMillis must be >= 0");
    if (periodMillis <= 0L) throw new IllegalArgumentException("periodMillis must be > 0");
    if (detector.supportsThreadedRegionSchedulers()) {
      return wrapPaperTask(
        server.getAsyncScheduler().runAtFixedRate(
          plugin,
          ignored -> task.run(),
          delayMillis,
          periodMillis,
          TimeUnit.MILLISECONDS
        )
      );
    }
    final long delayTicks = millisToTicks(delayMillis);
    final long periodTicks = Math.max(1L, periodMillis / 50L);
    return wrapBukkitTask(server.getScheduler().runTaskTimerAsynchronously(plugin, task, delayTicks, periodTicks));
  }

  @Override
  public @NotNull ScheduledTaskHandle runEntity(final @NotNull Entity entity, final @NotNull Runnable task) {
    return runEntity(entity, task, null);
  }

  @Override
  public @NotNull ScheduledTaskHandle runEntity(
    final @NotNull Entity entity,
    final @NotNull Runnable task,
    final @Nullable Runnable onRetired
  ) {
    Objects.requireNonNull(entity, "entity");
    Objects.requireNonNull(task, "task");
    final RegionTaskRouter router = tickQueueRouter;
    if (router != null) return router.runEntity(entity, task, onRetired);
    if (detector.supportsThreadedRegionSchedulers()) {
      final ScheduledTask scheduled = entity.getScheduler().run(plugin, ignored -> task.run(), onRetired);
      if (scheduled == null) {
        if (onRetired != null) onRetired.run();
        return CANCELLED_NOOP_HANDLE;
      }
      return wrapPaperTask(scheduled);
    }
    return wrapBukkitTask(server.getScheduler().runTask(plugin, task));
  }

  @Override
  public @NotNull ScheduledTaskHandle runEntityTimer(
    final @NotNull Entity entity,
    final @NotNull Runnable task,
    final long delayTicks,
    final long periodTicks,
    final @Nullable Runnable onRetired
  ) {
    Objects.requireNonNull(entity, "entity");
    Objects.requireNonNull(task, "task");
    if (delayTicks < 0L) throw new IllegalArgumentException("delayTicks must be >= 0");
    if (periodTicks <= 0L) throw new IllegalArgumentException("periodTicks must be > 0");
    final long effectiveDelay = Math.max(1L, delayTicks);
    if (detector.supportsThreadedRegionSchedulers()) {
      final ScheduledTask scheduled = entity.getScheduler().runAtFixedRate(
        plugin,
        ignored -> task.run(),
        onRetired,
        effectiveDelay,
        periodTicks
      );
      if (scheduled == null) {
        if (onRetired != null) onRetired.run();
        return CANCELLED_NOOP_HANDLE;
      }
      return wrapPaperTask(scheduled);
    }
    return wrapBukkitTask(server.getScheduler().runTaskTimer(plugin, task, effectiveDelay, periodTicks));
  }

  @Override
  public @NotNull ScheduledTaskHandle runLocation(final @NotNull Location location, final @NotNull Runnable task) {
    return runLocation(location, task, null);
  }

  @Override
  public @NotNull ScheduledTaskHandle runLocation(
    final @NotNull Location location,
    final @NotNull Runnable task,
    final @Nullable Runnable onRetired
  ) {
    Objects.requireNonNull(location, "location");
    Objects.requireNonNull(task, "task");
    if (location.getWorld() == null) throw new IllegalArgumentException("location world must not be null");
    final RegionTaskRouter router = tickQueueRouter;
    if (router != null) return router.runLocation(location, task, onRetired);
    if (detector.supportsThreadedRegionSchedulers()) {
      return wrapPaperTask(server.getRegionScheduler().run(plugin, location, ignored -> task.run()));
    }
    return wrapBukkitTask(server.getScheduler().runTask(plugin, task));
  }

  @Override
  public boolean isOwnedByCurrentRegion(final @NotNull Location location) {
    Objects.requireNonNull(location, "location");
    if (detector.supportsThreadedRegionSchedulers()) return server.isOwnedByCurrentRegion(location);
    return server.isPrimaryThread();
  }

  private static long millisToTicks(final long millis) {
    return millis == 0L ? 0L : Math.max(1L, millis / 50L);
  }

  private static ScheduledTaskHandle wrapPaperTask(final ScheduledTask task) {
    return new PaperTaskHandle(Objects.requireNonNull(task, "task"));
  }

  private static ScheduledTaskHandle wrapBukkitTask(final BukkitTask task) {
    return new BukkitTaskHandle(Objects.requireNonNull(task, "task"));
  }

  private static final class PaperTaskHandle implements ScheduledTaskHandle {

    private final ScheduledTask task;

    private PaperTaskHandle(final ScheduledTask task) {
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

  private static final class BukkitTaskHandle implements ScheduledTaskHandle {

    private final BukkitTask task;

    private BukkitTaskHandle(final BukkitTask task) {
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
