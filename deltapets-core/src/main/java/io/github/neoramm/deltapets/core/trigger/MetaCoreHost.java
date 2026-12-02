package io.github.neoramm.deltapets.core.trigger;

import io.github.neoramm.deltapets.core.scheduler.CoreSchedulerAdapter;
import io.github.neoramm.triggerengine.core.compile.LoadSession;
import io.github.neoramm.triggerengine.core.runtime.TriggerEngine;
import io.github.neoramm.triggerengine.paper.PaperTriggers;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.Function;

final class MetaCoreHost {

  private static final String METACORE_CLASS = "io.github.neoramm.metacore.MetaCore";
  private static final String METAMODULE_CLASS = "io.github.neoramm.metacore.MetaModule";

  private MetaCoreHost() {
  }

  static boolean isAvailable() {
    try {
      Class.forName(METACORE_CLASS, false, MetaCoreHost.class.getClassLoader());
      return true;
    } catch (final ClassNotFoundException ignored) {
      return false;
    }
  }

  static @Nullable TriggerEngine sharedEngineIfAvailable() {
    if (!isAvailable()) return null;
    try {
      final ClassLoader loader = MetaCoreHost.class.getClassLoader();
      final Class<?> metaCoreClass = Class.forName(METACORE_CLASS, true, loader);
      final MethodHandle triggersMethod = MethodHandles.publicLookup().findStatic(
        metaCoreClass,
        "triggers",
        MethodType.methodType(PaperTriggers.class)
      );
      final PaperTriggers paper = (PaperTriggers) triggersMethod.invokeExact();
      return paper.engine();
    } catch (final Throwable t) {
      throw new IllegalStateException("Failed to resolve shared MetaCore trigger engine", t);
    }
  }

  static ReactiveEngineBootstrap.EngineHost createShared(
    final String moduleId,
    final @Nullable CoreSchedulerAdapter schedulerAdapter,
    final Function<LoadSession, Runnable> sessionLoader
  ) {
    try {
      final ClassLoader loader = MetaCoreHost.class.getClassLoader();
      final Class<?> metaCoreClass = Class.forName(METACORE_CLASS, true, loader);
      final Class<?> metaModuleClass = Class.forName(METAMODULE_CLASS, true, loader);
      final MethodHandles.Lookup lookup = MethodHandles.publicLookup();

      final MethodHandle triggersMethod = lookup.findStatic(
        metaCoreClass,
        "triggers",
        MethodType.methodType(PaperTriggers.class)
      );
      final PaperTriggers paper = (PaperTriggers) triggersMethod.invokeExact();
      if (schedulerAdapter != null) schedulerAdapter.attachTickQueue(paper.tasks());

      final MethodHandle ofFactory = lookup.findStatic(
        metaModuleClass,
        "of",
        MethodType.methodType(metaModuleClass, String.class, Function.class)
      );
      final MethodHandle registerMethod = lookup.findStatic(
        metaCoreClass,
        "registerModule",
        MethodType.methodType(void.class, metaModuleClass)
      );
      final MethodHandle unregisterMethod = lookup.findStatic(
        metaCoreClass,
        "unregisterModule",
        MethodType.methodType(void.class, String.class)
      );

      final Object metaModule = ofFactory.invoke(moduleId, sessionLoader);
      return new ReactiveEngineBootstrap.EngineHost() {
        private boolean registered;

        @Override
        public TriggerEngine engine() {
          return paper.engine();
        }

        @Override
        public boolean isShared() {
          return true;
        }

        @Override
        public void start() {
          if (registered) return;
          try {
            registerMethod.invoke(metaModule);
            registered = true;
          } catch (final Throwable t) {
            throw new IllegalStateException("Failed to register MetaCore module '" + moduleId + "'", t);
          }
        }

        @Override
        public void shutdown() {
          if (schedulerAdapter != null) schedulerAdapter.detachTickQueue();
          if (!registered) return;
          registered = false;
          try {
            unregisterMethod.invoke(moduleId);
          } catch (final Throwable t) {
            throw new IllegalStateException("Failed to unregister MetaCore module '" + moduleId + "'", t);
          }
        }
      };
    } catch (final Throwable t) {
      throw new IllegalStateException("Failed to initialize shared MetaCore trigger host", t);
    }
  }
}
