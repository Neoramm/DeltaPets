package io.github.neoramm.deltapets.core.tick;

import io.github.neoramm.deltapets.api.model.ActivePet;
import io.github.neoramm.deltapets.api.scheduler.ScheduledTaskHandle;
import io.github.neoramm.deltapets.api.tick.PetTickStage;
import io.github.neoramm.deltapets.core.module.TickStageSink;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Compiled zero-branch active pet tick pipeline that cancels its scheduled task when no stages are active.
 */
public final class PetTickPipeline implements TickStageSink {

  private static final Logger DEFAULT_LOGGER = LoggerFactory.getLogger(PetTickPipeline.class.getSimpleName());
  private static final PetTickStage[] EMPTY_STAGES = new PetTickStage[0];
  private static final Comparator<StageEntry> STAGE_ORDER =
    Comparator.comparingInt(StageEntry::priority).thenComparingLong(StageEntry::order);

  private final Object lock = new Object();
  private final List<StageEntry> entries = new ArrayList<>();
  private final @Nullable Supplier<ScheduledTaskHandle> taskStarter;
  private final Logger logger;
  private long nextOrder;
  private @Nullable ScheduledTaskHandle periodicTask;
  private volatile PetTickStage[] compiled = EMPTY_STAGES;

  /**
   * Creates a manually driven tick pipeline with no attached periodic scheduler callback.
   */
  public PetTickPipeline() {
    this.taskStarter = null;
    this.logger = DEFAULT_LOGGER;
  }

  /**
   * Creates a tick pipeline that lazily starts and cancels its periodic task via {@code taskStarter}.
   */
  public PetTickPipeline(final @NotNull Supplier<ScheduledTaskHandle> taskStarter) {
    this(taskStarter, DEFAULT_LOGGER);
  }

  /**
   * Creates a tick pipeline with a periodic task starter and an explicit failure logger.
   */
  public PetTickPipeline(
    final @NotNull Supplier<ScheduledTaskHandle> taskStarter,
    final @NotNull Logger logger
  ) {
    this.taskStarter = Objects.requireNonNull(taskStarter, "taskStarter");
    this.logger = Objects.requireNonNull(logger, "logger");
  }

  @Override
  public void registerStage(final @NotNull String moduleId, final @NotNull PetTickStage stage, final int priority) {
    Objects.requireNonNull(moduleId, "moduleId");
    Objects.requireNonNull(stage, "stage");
    if (moduleId.isBlank()) throw new IllegalArgumentException("moduleId must not be blank");
    synchronized (lock) {
      entries.add(new StageEntry(moduleId, priority, nextOrder++, stage));
      rebuildLocked();
    }
  }

  @Override
  public void unregisterModule(final @NotNull String moduleId) {
    Objects.requireNonNull(moduleId, "moduleId");
    if (moduleId.isBlank()) throw new IllegalArgumentException("moduleId must not be blank");
    synchronized (lock) {
      if (entries.isEmpty()) return;
      boolean removed = false;
      final Iterator<StageEntry> iterator = entries.iterator();
      while (iterator.hasNext()) {
        if (iterator.next().moduleId().equals(moduleId)) {
          iterator.remove();
          removed = true;
        }
      }
      if (removed) rebuildLocked();
    }
  }

  @Override
  public void recompile() {
    synchronized (lock) {
      rebuildLocked();
    }
  }

  /**
   * Executes every active compiled tick stage for {@code pet} using a zero-allocation indexed loop.
   */
  public void tick(final @NotNull ActivePet pet, final long tickCount) {
    final PetTickStage[] stages = this.compiled;
    for (int i = 0; i < stages.length; i++) runStageSafely(stages[i], pet, tickCount);
  }

  /**
   * Executes every active compiled tick stage across all supplied active pets without iterator allocation.
   */
  public void tickAll(final @NotNull List<? extends ActivePet> pets, final long tickCount) {
    final PetTickStage[] stages = this.compiled;
    if (stages.length == 0) return;
    for (int p = 0, petCount = pets.size(); p < petCount; p++) {
      final ActivePet pet = pets.get(p);
      for (int s = 0; s < stages.length; s++) runStageSafely(stages[s], pet, tickCount);
    }
  }

  private void runStageSafely(final PetTickStage stage, final ActivePet pet, final long tickCount) {
    try {
      stage.tick(pet, tickCount);
    } catch (final RuntimeException failure) {
      logger.error("Pet tick stage {} failed for pet {}", stage.getClass().getName(), pet.uuid(), failure);
    }
  }

  /**
   * Removes all registered stages and cancels any active periodic pipeline task.
   */
  public void shutdown() {
    synchronized (lock) {
      entries.clear();
      compiled = EMPTY_STAGES;
      cancelTaskLocked();
    }
  }

  /**
   * Returns the number of compiled stages currently active in the execution array.
   */
  public int stageCount() {
    return compiled.length;
  }

  /**
   * Checks whether the compiled stage pipeline currently contains zero stages.
   */
  public boolean isEmpty() {
    return compiled.length == 0;
  }

  /**
   * Indicates whether the periodic pipeline task is currently active and uncancelled.
   */
  public boolean isTaskRunning() {
    synchronized (lock) {
      return periodicTask != null && !periodicTask.isCancelled();
    }
  }

  private void rebuildLocked() {
    if (entries.isEmpty()) {
      compiled = EMPTY_STAGES;
      cancelTaskLocked();
      return;
    }
    entries.sort(STAGE_ORDER);
    final PetTickStage[] next = new PetTickStage[entries.size()];
    for (int i = 0; i < entries.size(); i++) next[i] = entries.get(i).stage();
    compiled = next;
    ensureTaskRunningLocked();
  }

  private void ensureTaskRunningLocked() {
    if (taskStarter == null) return;
    if (periodicTask != null && !periodicTask.isCancelled()) return;
    periodicTask = Objects.requireNonNull(taskStarter.get(), "taskStarter must not return null");
  }

  private void cancelTaskLocked() {
    if (periodicTask == null) return;
    periodicTask.cancel();
    periodicTask = null;
  }

  private record StageEntry(String moduleId, int priority, long order, PetTickStage stage) {
  }
}
