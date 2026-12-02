package io.github.neoramm.deltapets.core.config;

import io.github.neoramm.fastminimessage.v2.MiniMessageCompiler;
import io.github.neoramm.fastminimessage.v2.ResolverRegistry;
import io.github.neoramm.fastminimessage.v2.model.PayloadSchema;
import io.github.neoramm.fastminimessage.v2.model.Placeholder;
import io.github.neoramm.fastminimessage.v2.model.PreComponentTree;
import io.github.neoramm.fastminimessage.v2.model.RenderScope;
import io.github.neoramm.fastminimessage.v2.model.RuntimeTagBridge;
import io.github.neoramm.fastminimessage.v2.model.TagResolver;
import io.github.neoramm.fastminimessage.v2.tag.CompileContext;
import io.github.neoramm.fastminimessage.v2.tag.TagArgs;
import net.kyori.adventure.identity.Identity;
import net.kyori.adventure.pointer.Pointered;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

final class FastMiniMessageCompiler implements LangManager.TemplateCompiler {

  private static final PayloadSchema SCHEMA;
  private static final Map<String, PayloadSchema.Key<String>> KEYS_BY_NAME;
  private static final MiniMessageCompiler COMPILER;

  static {
    final PayloadSchema.Builder schemaBuilder = PayloadSchema.builderWithDefaults();
    final LangPlaceholder[] placeholders = LangPlaceholder.values();
    final Map<String, PayloadSchema.Key<String>> keys = new HashMap<>(placeholders.length * 2);
    for (final LangPlaceholder langPlaceholder : placeholders) {
      final String name = langPlaceholder.key();
      keys.put(name, schemaBuilder.optionalKey(name, String.class));
    }
    SCHEMA = schemaBuilder.build();
    KEYS_BY_NAME = Map.copyOf(keys);
    final ResolverRegistry registry = ResolverRegistry.withDefaults(SCHEMA);
    for (final LangPlaceholder placeholder : placeholders) {
      final String name = placeholder.key();
      final PayloadSchema.Key<String> key = keys.get(name);
      final boolean viewerNameFallback = "player".equals(name) || "name".equals(name);
      registry.registerPlaceholder(
        name,
        (final TagArgs args, final CompileContext context) -> {
          final Component fallback = fallbackComponent(context.name(), args);
          return (final RenderScope scope) -> {
            final String value = scope.payloadOrNull(key);
            if (value != null) return value.isEmpty() ? Component.empty() : Component.text(value);
            if (viewerNameFallback) {
              final Pointered viewer = scope.viewer();
              if (viewer != null) {
                final String viewerName = viewer.get(Identity.NAME).orElse(null);
                if (viewerName != null) return viewerName.isEmpty() ? Component.empty() : Component.text(viewerName);
              }
            }
            return fallback;
          };
        }
      );
    }
    COMPILER = new MiniMessageCompiler(registry);
  }

  @Override
  public boolean isFastMiniMessage() {
    return true;
  }

  @Override
  public @NotNull LangManager.CompiledTemplate compile(final @NotNull String template) {
    final PreComponentTree tree = COMPILER.compile(template);
    if (tree.isStatic()) return new LangManager.StaticTemplate(template, tree.render());
    return new DynamicTreeTemplate(template, tree);
  }

  @Override
  public @NotNull @Unmodifiable List<Component> renderList(
    final @NotNull List<LangManager.CompiledTemplate> entries,
    final @Nullable Pointered viewer,
    final @NotNull Map<String, String> placeholders
  ) {
    if (viewer == null && placeholders.isEmpty()) {
      final List<Component> rendered = new ArrayList<>(entries.size());
      for (int i = 0, size = entries.size(); i < size; i++) rendered.add(entries.get(i).render());
      return Collections.unmodifiableList(rendered);
    }
    RenderScope.Mutable sharedScope = null;
    final List<Component> rendered = new ArrayList<>(entries.size());
    for (int i = 0, size = entries.size(); i < size; i++) {
      final LangManager.CompiledTemplate entry = entries.get(i);
      if (entry instanceof final DynamicTreeTemplate dynamic) {
        if (sharedScope == null) sharedScope = populateScope(viewer, placeholders);
        rendered.add(dynamic.tree.render(sharedScope));
      } else rendered.add(entry.render(viewer, placeholders));
    }
    return Collections.unmodifiableList(rendered);
  }

  static MiniMessageCompiler compiler() {
    return COMPILER;
  }

  static PayloadSchema schema() {
    return SCHEMA;
  }

  private static Component fallbackComponent(final String tagName, final TagArgs args) {
    final int argCount = args.size();
    if (argCount == 0) return Component.text("<" + tagName + ">");
    final StringBuilder literal = new StringBuilder(tagName.length() + argCount * 8 + 2);
    literal.append('<').append(tagName);
    for (int i = 0; i < argCount; i++) literal.append(':').append(args.raw(i, ""));
    literal.append('>');
    return Component.text(literal.toString());
  }

  private static @Nullable PayloadSchema.Key<String> findKey(final String name) {
    final PayloadSchema.Key<String> direct = KEYS_BY_NAME.get(name);
    if (direct != null) return direct;
    for (int i = 0, len = name.length(); i < len; i++) {
      final char c = name.charAt(i);
      if (c >= 'A' && c <= 'Z') return KEYS_BY_NAME.get(name.toLowerCase(Locale.ROOT));
    }
    return null;
  }

  private static RenderScope.Mutable populateScope(
    final @Nullable Pointered viewer,
    final Map<String, String> placeholders
  ) {
    final RenderScope.Mutable scope = RenderScope.mutable(SCHEMA).viewer(viewer);
    if (placeholders.isEmpty()) return scope;
    List<RuntimeTagBridge> unknownBridges = null;
    for (final Map.Entry<String, String> entry : placeholders.entrySet()) {
      final String keyName = Objects.requireNonNull(entry.getKey(), "placeholder key");
      final String value = Objects.requireNonNull(entry.getValue(), "placeholder value");
      final PayloadSchema.Key<String> key = findKey(keyName);
      if (key != null) scope.payload(key, value);
      else {
        if (unknownBridges == null) unknownBridges = new ArrayList<>(2);
        unknownBridges.add(Placeholder.ofUnparsed(keyName, value));
      }
    }
    if (unknownBridges != null) {
      scope.payload(
        PayloadSchema.RUNTIME_TAGS_KEY,
        TagResolver.combine(unknownBridges.toArray(RuntimeTagBridge[]::new))
      );
    }
    return scope;
  }

  private static void populatePairWithFallback(
    final RenderScope.Mutable scope,
    final String k1,
    final String v1,
    final @Nullable PayloadSchema.Key<String> key1,
    final String k2,
    final String v2,
    final @Nullable PayloadSchema.Key<String> key2
  ) {
    if (key1 != null) {
      scope.payload(key1, v1);
      scope.payload(PayloadSchema.RUNTIME_TAGS_KEY, Placeholder.ofUnparsed(k2, v2));
      return;
    }
    if (key2 != null) {
      scope.payload(key2, v2);
      scope.payload(PayloadSchema.RUNTIME_TAGS_KEY, Placeholder.ofUnparsed(k1, v1));
      return;
    }
    scope.payload(
      PayloadSchema.RUNTIME_TAGS_KEY,
      TagResolver.combine(Placeholder.ofUnparsed(k1, v1), Placeholder.ofUnparsed(k2, v2))
    );
  }

  static final class DynamicTreeTemplate implements LangManager.CompiledTemplate {

    private final String raw;
    private final PreComponentTree tree;

    private DynamicTreeTemplate(final String raw, final PreComponentTree tree) {
      this.raw = raw;
      this.tree = tree;
    }

    PreComponentTree tree() {
      return tree;
    }

    @Override
    public @NotNull String raw() {
      return raw;
    }

    @Override
    public @NotNull Component render(final @Nullable Pointered viewer) {
      if (viewer == null) return tree.render();
      return tree.render(RenderScope.mutable(SCHEMA).viewer(viewer));
    }

    @Override
    public @NotNull Component render(
      final @Nullable Pointered viewer,
      final @NotNull String k1,
      final @NotNull String v1
    ) {
      final PayloadSchema.Key<String> key1 = findKey(k1);
      final RenderScope.Mutable scope = RenderScope.mutable(SCHEMA).viewer(viewer);
      if (key1 != null) scope.payload(key1, v1);
      else scope.payload(PayloadSchema.RUNTIME_TAGS_KEY, Placeholder.ofUnparsed(k1, v1));
      return tree.render(scope);
    }

    @Override
    public @NotNull Component render(
      final @Nullable Pointered viewer,
      final @NotNull String k1,
      final @NotNull String v1,
      final @NotNull String k2,
      final @NotNull String v2
    ) {
      final PayloadSchema.Key<String> key1 = findKey(k1);
      final PayloadSchema.Key<String> key2 = findKey(k2);
      final RenderScope.Mutable scope = RenderScope.mutable(SCHEMA).viewer(viewer);
      if (key1 != null && key2 != null) {
        scope.payload(key1, v1);
        scope.payload(key2, v2);
      } else populatePairWithFallback(scope, k1, v1, key1, k2, v2, key2);
      return tree.render(scope);
    }

    @Override
    public @NotNull Component render(
      final @Nullable Pointered viewer,
      final @NotNull Map<String, String> placeholders
    ) {
      if (placeholders.isEmpty()) return render(viewer);
      return tree.render(populateScope(viewer, placeholders));
    }
  }
}
