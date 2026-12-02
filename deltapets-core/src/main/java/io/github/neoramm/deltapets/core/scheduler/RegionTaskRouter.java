package io.github.neoramm.deltapets.core.scheduler;

import io.github.neoramm.deltapets.api.scheduler.ScheduledTaskHandle;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

interface RegionTaskRouter {

  @NotNull ScheduledTaskHandle runEntity(
    final @NotNull Entity entity,
    final @NotNull Runnable task,
    final @Nullable Runnable onRetired
  );

  @NotNull ScheduledTaskHandle runLocation(
    final @NotNull Location location,
    final @NotNull Runnable task,
    final @Nullable Runnable onRetired
  );
}
