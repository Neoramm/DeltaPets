package io.github.neoramm.deltapets.core.trigger;

import io.github.neoramm.deltapets.core.scheduler.CoreSchedulerAdapter;
import io.github.neoramm.triggerengine.core.runtime.TriggerEngine;
import io.github.neoramm.triggerengine.paper.PaperTriggers;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

final class PaperReactiveHost {

    private PaperReactiveHost() {
    }

    static ReactiveEngineBootstrap.EngineHost createStandalone(
            final Plugin plugin,
            final @Nullable CoreSchedulerAdapter schedulerAdapter
    ) {
        final PaperTriggers paper = PaperTriggers.create(plugin);
        if (schedulerAdapter != null) schedulerAdapter.attachTickQueue(paper.tasks());
        return new ReactiveEngineBootstrap.EngineHost() {
            @Override
            public TriggerEngine engine() {
                return paper.engine();
            }

            @Override
            public boolean isShared() {
                return false;
            }

            @Override
            public void start() {
                paper.start();
            }

            @Override
            public void shutdown() {
                if (schedulerAdapter != null) schedulerAdapter.detachTickQueue();
                paper.shutdown();
            }
        };
    }
}
