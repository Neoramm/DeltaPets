package io.github.neoramm.deltapets.core.config;

import io.github.neoramm.fastminimessage.v2.MiniMessageCompiler;
import io.github.neoramm.fastminimessage.v2.model.PayloadSchema;
import io.github.neoramm.fastminimessage.v2.model.Placeholder;
import io.github.neoramm.fastminimessage.v2.model.PreComponentTree;
import io.github.neoramm.fastminimessage.v2.model.RuntimeTagBridge;
import io.github.neoramm.fastminimessage.v2.model.TagResolver;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

final class FastMiniMessageCompiler implements LangManager.TemplateCompiler {

    private final MiniMessageCompiler compiler = MiniMessageCompiler.defaults();

    @Override
    public boolean isFastMiniMessage() {
        return true;
    }

    @Override
    public @NotNull LangManager.CompiledTemplate compile(final @NotNull String template) {
        final PreComponentTree tree = compiler.compile(template);
        if (tree.isStatic()) {
            return new LangManager.StaticTemplate(template, tree.render());
        }
        return new DynamicTreeTemplate(template, tree);
    }

    private static final class DynamicTreeTemplate implements LangManager.CompiledTemplate {

        private final String raw;
        private final PreComponentTree tree;

        private DynamicTreeTemplate(final String raw, final PreComponentTree tree) {
            this.raw = raw;
            this.tree = tree;
        }

        @Override
        public @NotNull String raw() {
            return raw;
        }

        @Override
        public @NotNull Component render() {
            return tree.render();
        }

        @Override
        public @NotNull Component render(final @NotNull String k1, final @NotNull String v1) {
            return tree.render(scope -> scope.payload(
                    PayloadSchema.RUNTIME_TAGS_KEY,
                    Placeholder.ofUnparsed(k1, v1)
            ));
        }

        @Override
        public @NotNull Component render(
                final @NotNull String k1,
                final @NotNull String v1,
                final @NotNull String k2,
                final @NotNull String v2
        ) {
            return tree.render(scope -> scope.payload(
                    PayloadSchema.RUNTIME_TAGS_KEY,
                    TagResolver.combine(Placeholder.ofUnparsed(k1, v1), Placeholder.ofUnparsed(k2, v2))
            ));
        }

        @Override
        public @NotNull Component render(final @NotNull Map<String, String> placeholders) {
            if (placeholders.isEmpty()) return tree.render();
            final RuntimeTagBridge[] bridges = new RuntimeTagBridge[placeholders.size()];
            int index = 0;
            for (final Map.Entry<String, String> entry : placeholders.entrySet()) {
                bridges[index++] = Placeholder.ofUnparsed(entry.getKey(), entry.getValue());
            }
            return tree.render(scope -> scope.payload(
                    PayloadSchema.RUNTIME_TAGS_KEY,
                    TagResolver.combine(bridges)
            ));
        }
    }
}
