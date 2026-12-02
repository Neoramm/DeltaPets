package io.github.neoramm.deltapets.core.config;

import io.github.neoramm.deltapets.core.config.YamlStreamReader.YamlMap;
import net.kyori.adventure.identity.Identity;
import net.kyori.adventure.pointer.Pointered;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Selective multi-language message manager loading only active-module keys and precompiling MiniMessage templates.
 */
public final class LangManager {

  private static final Map<String, String> MODULE_SECTION_OWNERS = createModuleSectionOwners();
  private static final boolean FAST_MINIMESSAGE_PRESENT = detectFastMiniMessage();

  private final TemplateCompiler compiler;
  private volatile String defaultLocale;
  private volatile LocaleState state = LocaleState.EMPTY;

  /**
   * Creates a language manager defaulting to {@code en_US} using the fastest available MiniMessage compiler.
   */
  public LangManager() {
    this(CoreConfig.DEFAULT_LANGUAGE);
  }

  /**
   * Creates a language manager with the specified fallback locale using the fastest available compiler.
   */
  public LangManager(final @NotNull String defaultLocale) {
    this(defaultLocale, createCompiler());
  }

  private LangManager(final @NotNull String defaultLocale, final TemplateCompiler compiler) {
    Objects.requireNonNull(defaultLocale, "defaultLocale");
    if (defaultLocale.isBlank()) throw new IllegalArgumentException("defaultLocale must not be blank");
    this.defaultLocale = defaultLocale;
    this.compiler = compiler;
  }

  /**
   * Updates the default fallback locale code used when a requested locale lacks a translation key.
   */
  public void defaultLocale(final @NotNull String defaultLocale) {
    Objects.requireNonNull(defaultLocale, "defaultLocale");
    if (defaultLocale.isBlank()) throw new IllegalArgumentException("defaultLocale must not be blank");
    this.defaultLocale = defaultLocale;
  }

  /**
   * Returns the configured fallback locale identifier.
   */
  public @NotNull String defaultLocale() {
    return defaultLocale;
  }

  /**
   * Indicates whether precompilation is backed by the {@code fastminimessage} compiler at runtime.
   */
  public boolean isFastMiniMessageActive() {
    return compiler.isFastMiniMessage();
  }

  /**
   * Loads and precompiles all {@code *.yml} locale files in {@code langDirectory} for enabled modules.
   */
  public synchronized @NotNull @Unmodifiable Set<String> loadDirectory(
    final @NotNull Path langDirectory,
    final @NotNull ModulesConfig modules
  ) {
    Objects.requireNonNull(langDirectory, "langDirectory");
    Objects.requireNonNull(modules, "modules");
    if (!Files.exists(langDirectory)) {
      clear();
      return Set.of();
    }
    if (!Files.isDirectory(langDirectory)) {
      throw new IllegalArgumentException("langDirectory must be a directory: " + langDirectory);
    }

    final List<Path> files = YamlStreamReader.collectYamlFiles(langDirectory, "language");
    if (files.isEmpty()) {
      this.state = LocaleState.EMPTY;
      return Set.of();
    }
    final Map<String, LocaleBundle> nextLocales = new LinkedHashMap<>(files.size() * 2);
    final Map<String, String> nextAliases = new LinkedHashMap<>(files.size() * 2);
    final Set<String> skippedAll = new LinkedHashSet<>();

    for (int i = 0; i < files.size(); i++) {
      final Path file = files.get(i);
      final String fileName = file.getFileName().toString();
      final String locale = YamlStreamReader.stripYamlExtension(fileName);
      try (final Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
        final LocaleBundle bundle = parseBundle(fileName, reader, modules, skippedAll);
        nextLocales.put(locale, bundle);
        nextAliases.put(normalizeLocale(locale), locale);
      } catch (final IOException e) {
        throw new UncheckedIOException("Failed to read language file " + file, e);
      }
    }
    this.state = new LocaleState(Map.copyOf(nextLocales), Map.copyOf(nextAliases));
    return Collections.unmodifiableSet(skippedAll);
  }

  /**
   * Parses and registers a single locale bundle from YAML text, skipping disabled module sections.
   */
  public @NotNull @Unmodifiable Set<String> loadLocale(
    final @NotNull String locale,
    final @NotNull String yaml,
    final @NotNull ModulesConfig modules
  ) {
    Objects.requireNonNull(yaml, "yaml");
    return loadLocale(locale, new StringReader(yaml), modules);
  }

  /**
   * Parses and registers a single locale bundle from a reader, skipping disabled module sections.
   */
  public @NotNull @Unmodifiable Set<String> loadLocale(
    final @NotNull String locale,
    final @NotNull Reader reader,
    final @NotNull ModulesConfig modules
  ) {
    Objects.requireNonNull(locale, "locale");
    Objects.requireNonNull(reader, "reader");
    Objects.requireNonNull(modules, "modules");
    if (locale.isBlank()) throw new IllegalArgumentException("locale must not be blank");

    final Set<String> skipped = new LinkedHashSet<>();
    final LocaleBundle bundle = parseBundle(locale + ".yml", reader, modules, skipped);
    synchronized (this) {
      final LocaleState current = this.state;
      final Map<String, LocaleBundle> nextLocales = new LinkedHashMap<>(current.locales());
      nextLocales.put(locale, bundle);
      final Map<String, String> nextAliases = new LinkedHashMap<>(current.aliases());
      nextAliases.put(normalizeLocale(locale), locale);
      this.state = new LocaleState(Map.copyOf(nextLocales), Map.copyOf(nextAliases));
    }
    return Collections.unmodifiableSet(skipped);
  }

  /**
   * Clears all loaded and precompiled locale templates from memory.
   */
  public synchronized void clear() {
    state = LocaleState.EMPTY;
  }

  /**
   * Captures an opaque snapshot of the currently loaded locales for rollback on failed reloads.
   */
  @ApiStatus.Internal
  public synchronized @NotNull LocaleSnapshot snapshotState() {
    return new LocaleSnapshot(defaultLocale, state);
  }

  /**
   * Restores a previously captured locale bundle snapshot atomically.
   */
  @ApiStatus.Internal
  public synchronized void restoreState(final @NotNull LocaleSnapshot snapshot) {
    Objects.requireNonNull(snapshot, "snapshot");
    this.defaultLocale = snapshot.defaultLocale;
    this.state = snapshot.state;
  }

  /**
   * Checks whether a message key was loaded for the given locale or the fallback locale.
   */
  public boolean hasKey(final @NotNull String locale, final @NotNull String key) {
    Objects.requireNonNull(locale, "locale");
    Objects.requireNonNull(key, "key");
    return findEntry(locale, key) != null;
  }

  /**
   * Returns the raw unrendered template string for {@code key}, or {@code null} if not loaded.
   */
  public @Nullable String raw(final @NotNull String locale, final @NotNull String key) {
    Objects.requireNonNull(locale, "locale");
    Objects.requireNonNull(key, "key");
    final CompiledTemplate entry = findEntry(locale, key);
    return entry == null ? null : entry.raw();
  }

  /**
   * Renders a precompiled static or parameterless message component for the requested locale.
   */
  public @NotNull Component component(final @NotNull String locale, final @NotNull String key) {
    return component(locale, key, (Pointered) null);
  }

  /**
   * Renders a precompiled message component for the requested locale and optional Adventure viewer.
   */
  public @NotNull Component component(
    final @NotNull String locale,
    final @NotNull String key,
    final @Nullable Pointered viewer
  ) {
    Objects.requireNonNull(locale, "locale");
    Objects.requireNonNull(key, "key");
    final CompiledTemplate entry = findEntry(locale, key);
    return entry == null ? Component.text(key) : entry.render(viewer);
  }

  /**
   * Renders a precompiled message component resolved against the viewer's locale and identity.
   */
  public @NotNull Component component(final @NotNull Pointered viewer, final @NotNull String key) {
    Objects.requireNonNull(viewer, "viewer");
    return component(localeFor(viewer), key, viewer);
  }

  /**
   * Renders a precompiled message component substituting one placeholder key-value pair.
   */
  public @NotNull Component component(
    final @NotNull String locale,
    final @NotNull String key,
    final @NotNull String placeholderKey,
    final @NotNull String placeholderValue
  ) {
    return component(locale, key, null, placeholderKey, placeholderValue);
  }

  /**
   * Renders a precompiled message component for an optional viewer substituting one placeholder pair.
   */
  public @NotNull Component component(
    final @NotNull String locale,
    final @NotNull String key,
    final @Nullable Pointered viewer,
    final @NotNull String placeholderKey,
    final @NotNull String placeholderValue
  ) {
    Objects.requireNonNull(locale, "locale");
    Objects.requireNonNull(key, "key");
    Objects.requireNonNull(placeholderKey, "placeholderKey");
    Objects.requireNonNull(placeholderValue, "placeholderValue");
    final CompiledTemplate entry = findEntry(locale, key);
    return entry == null ? Component.text(key) : entry.render(viewer, placeholderKey, placeholderValue);
  }

  /**
   * Renders a precompiled message component for a viewer substituting one placeholder pair.
   */
  public @NotNull Component component(
    final @NotNull Pointered viewer,
    final @NotNull String key,
    final @NotNull String placeholderKey,
    final @NotNull String placeholderValue
  ) {
    Objects.requireNonNull(viewer, "viewer");
    return component(localeFor(viewer), key, viewer, placeholderKey, placeholderValue);
  }

  /**
   * Renders a precompiled message component substituting two placeholder key-value pairs.
   */
  public @NotNull Component component(
    final @NotNull String locale,
    final @NotNull String key,
    final @NotNull String k1,
    final @NotNull String v1,
    final @NotNull String k2,
    final @NotNull String v2
  ) {
    return component(locale, key, null, k1, v1, k2, v2);
  }

  /**
   * Renders a precompiled message component for an optional viewer substituting two placeholder pairs.
   */
  public @NotNull Component component(
    final @NotNull String locale,
    final @NotNull String key,
    final @Nullable Pointered viewer,
    final @NotNull String k1,
    final @NotNull String v1,
    final @NotNull String k2,
    final @NotNull String v2
  ) {
    Objects.requireNonNull(locale, "locale");
    Objects.requireNonNull(key, "key");
    Objects.requireNonNull(k1, "k1");
    Objects.requireNonNull(v1, "v1");
    Objects.requireNonNull(k2, "k2");
    Objects.requireNonNull(v2, "v2");
    final CompiledTemplate entry = findEntry(locale, key);
    return entry == null ? Component.text(key) : entry.render(viewer, k1, v1, k2, v2);
  }

  /**
   * Renders a precompiled message component for a viewer substituting two placeholder pairs.
   */
  public @NotNull Component component(
    final @NotNull Pointered viewer,
    final @NotNull String key,
    final @NotNull String k1,
    final @NotNull String v1,
    final @NotNull String k2,
    final @NotNull String v2
  ) {
    Objects.requireNonNull(viewer, "viewer");
    return component(localeFor(viewer), key, viewer, k1, v1, k2, v2);
  }

  /**
   * Renders a precompiled message component substituting all supplied placeholder values.
   */
  public @NotNull Component component(
    final @NotNull String locale,
    final @NotNull String key,
    final @NotNull Map<String, String> placeholders
  ) {
    return component(locale, key, null, placeholders);
  }

  /**
   * Renders a precompiled message component for an optional viewer substituting all supplied placeholders.
   */
  public @NotNull Component component(
    final @NotNull String locale,
    final @NotNull String key,
    final @Nullable Pointered viewer,
    final @NotNull Map<String, String> placeholders
  ) {
    Objects.requireNonNull(locale, "locale");
    Objects.requireNonNull(key, "key");
    Objects.requireNonNull(placeholders, "placeholders");
    final CompiledTemplate entry = findEntry(locale, key);
    return entry == null ? Component.text(key) : entry.render(viewer, placeholders);
  }

  /**
   * Renders a precompiled message component for a viewer substituting all supplied placeholders.
   */
  public @NotNull Component component(
    final @NotNull Pointered viewer,
    final @NotNull String key,
    final @NotNull Map<String, String> placeholders
  ) {
    Objects.requireNonNull(viewer, "viewer");
    return component(localeFor(viewer), key, viewer, placeholders);
  }

  /**
   * Renders a precompiled multi-line component list for {@code key}, returning an empty list if absent.
   */
  public @NotNull @Unmodifiable List<Component> componentList(
    final @NotNull String locale,
    final @NotNull String key
  ) {
    return componentList(locale, key, (Pointered) null);
  }

  /**
   * Renders a precompiled multi-line component list for an optional viewer, returning an empty list if absent.
   */
  public @NotNull @Unmodifiable List<Component> componentList(
    final @NotNull String locale,
    final @NotNull String key,
    final @Nullable Pointered viewer
  ) {
    return componentList(locale, key, viewer, Map.of());
  }

  /**
   * Renders a precompiled multi-line component list resolved against the viewer's locale and identity.
   */
  public @NotNull @Unmodifiable List<Component> componentList(
    final @NotNull Pointered viewer,
    final @NotNull String key
  ) {
    Objects.requireNonNull(viewer, "viewer");
    return componentList(localeFor(viewer), key, viewer, Map.of());
  }

  /**
   * Renders a precompiled multi-line component list with placeholder substitution.
   */
  public @NotNull @Unmodifiable List<Component> componentList(
    final @NotNull String locale,
    final @NotNull String key,
    final @NotNull Map<String, String> placeholders
  ) {
    return componentList(locale, key, null, placeholders);
  }

  /**
   * Renders a precompiled multi-line component list for an optional viewer with placeholder substitution.
   */
  public @NotNull @Unmodifiable List<Component> componentList(
    final @NotNull String locale,
    final @NotNull String key,
    final @Nullable Pointered viewer,
    final @NotNull Map<String, String> placeholders
  ) {
    Objects.requireNonNull(locale, "locale");
    Objects.requireNonNull(key, "key");
    Objects.requireNonNull(placeholders, "placeholders");
    final List<CompiledTemplate> entries = findListEntry(locale, key);
    if (entries == null || entries.isEmpty()) return List.of();
    return compiler.renderList(entries, viewer, placeholders);
  }

  /**
   * Renders a precompiled multi-line component list for a viewer with placeholder substitution.
   */
  public @NotNull @Unmodifiable List<Component> componentList(
    final @NotNull Pointered viewer,
    final @NotNull String key,
    final @NotNull Map<String, String> placeholders
  ) {
    Objects.requireNonNull(viewer, "viewer");
    return componentList(localeFor(viewer), key, viewer, placeholders);
  }

  /**
   * Returns an unmodifiable set of all currently loaded locale identifiers.
   */
  public @NotNull @Unmodifiable Set<String> loadedLocales() {
    return state.locales().keySet();
  }

  /**
   * Returns an unmodifiable set of message keys loaded for {@code locale}.
   */
  public @NotNull @Unmodifiable Set<String> keys(final @NotNull String locale) {
    Objects.requireNonNull(locale, "locale");
    final LocaleBundle bundle = resolveBundle(locale);
    if (bundle == null) return Set.of();
    final Set<String> allKeys = new LinkedHashSet<>(bundle.scalars().keySet());
    allKeys.addAll(bundle.lists().keySet());
    return Collections.unmodifiableSet(allKeys);
  }

  @Nullable CompiledTemplate findEntry(final String locale, final String key) {
    final LocaleBundle primary = resolveBundle(locale);
    if (primary != null) {
      final CompiledTemplate entry = primary.scalars().get(key);
      if (entry != null) return entry;
    }
    final LocaleBundle fallback = resolveBundle(defaultLocale);
    if (fallback == null || fallback == primary) return null;
    return fallback.scalars().get(key);
  }

  private @Nullable List<CompiledTemplate> findListEntry(final String locale, final String key) {
    final LocaleBundle primary = resolveBundle(locale);
    if (primary != null) {
      final List<CompiledTemplate> entries = primary.lists().get(key);
      if (entries != null) return entries;
    }
    final LocaleBundle fallback = resolveBundle(defaultLocale);
    if (fallback == null || fallback == primary) return null;
    return fallback.lists().get(key);
  }

  private @Nullable LocaleBundle resolveBundle(final String locale) {
    final LocaleState current = this.state;
    final LocaleBundle exact = current.locales().get(locale);
    if (exact != null) return exact;
    final String canonical = current.aliases().get(normalizeLocale(locale));
    return canonical == null ? null : current.locales().get(canonical);
  }

  private LocaleBundle parseBundle(
    final String sourceName,
    final Reader reader,
    final ModulesConfig modules,
    final Set<String> skippedCollector
  ) {
    final YamlMap root = YamlStreamReader.parseSelectiveMap(
      sourceName,
      reader,
      (final String ignored, final String topKey) -> shouldLoadSection(topKey, modules),
      null,
      skippedCollector
    );
    if (root.isEmpty()) return LocaleBundle.EMPTY;
    final Map<String, CompiledTemplate> scalars = new LinkedHashMap<>();
    final Map<String, List<CompiledTemplate>> lists = new LinkedHashMap<>();
    flattenAndCompile("", root, scalars, lists);
    return new LocaleBundle(
      scalars.isEmpty() ? Map.of() : Collections.unmodifiableMap(scalars),
      lists.isEmpty() ? Map.of() : Collections.unmodifiableMap(lists)
    );
  }

  private void flattenAndCompile(
    final String prefix,
    final YamlMap map,
    final Map<String, CompiledTemplate> scalars,
    final Map<String, List<CompiledTemplate>> lists
  ) {
    for (final Map.Entry<String, Object> entry : map.rawMap().entrySet()) {
      final String key = prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
      final Object value = entry.getValue();
      if (value == null) continue;
      if (value instanceof final YamlMap nested) flattenAndCompile(key, nested, scalars, lists);
      else if (value instanceof final List<?> list) {
        final List<CompiledTemplate> compiledList = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
          final Object element = list.get(i);
          if (element != null) compiledList.add(compiler.compile(String.valueOf(element)));
        }
        lists.put(key, List.copyOf(compiledList));
      } else scalars.put(key, compiler.compile(String.valueOf(value)));
    }
  }

  private @NotNull String localeFor(final @NotNull Pointered viewer) {
    final Locale viewerLocale = viewer.get(Identity.LOCALE).orElse(null);
    return viewerLocale == null ? defaultLocale : viewerLocale.toString();
  }

  private static boolean shouldLoadSection(final String topKey, final ModulesConfig modules) {
    final String ownerModule = MODULE_SECTION_OWNERS.get(topKey.toLowerCase(Locale.ROOT));
    return ownerModule == null || modules.isModuleEnabled(ownerModule);
  }

  private static String normalizeLocale(final String locale) {
    return locale.trim().toLowerCase(Locale.ROOT).replace('-', '_');
  }

  private static Map<String, String> createModuleSectionOwners() {
    final Map<String, String> owners = new ConcurrentHashMap<>(32);
    owners.put("cosmetics", ModulesConfig.FEATURE_COSMETICS_ACTIONS);
    owners.put(ModulesConfig.FEATURE_COSMETICS_ACTIONS, ModulesConfig.FEATURE_COSMETICS_ACTIONS);
    owners.put("care", ModulesConfig.FEATURE_CARE_MISSIONS);
    owners.put(ModulesConfig.FEATURE_CARE_MISSIONS, ModulesConfig.FEATURE_CARE_MISSIONS);
    owners.put("backpack", ModulesConfig.FEATURE_BACKPACK_PICKUP);
    owners.put(ModulesConfig.FEATURE_BACKPACK_PICKUP, ModulesConfig.FEATURE_BACKPACK_PICKUP);
    owners.put("rpg-progression", ModulesConfig.FEATURE_RPG_PROGRESSION);
    owners.put("levelling", ModulesConfig.FEATURE_RPG_PROGRESSION);
    owners.put(ModulesConfig.FEATURE_RPG_PROGRESSION, ModulesConfig.FEATURE_RPG_PROGRESSION);
    owners.put("rpg-combat", ModulesConfig.FEATURE_RPG_COMBAT);
    owners.put("combat", ModulesConfig.FEATURE_RPG_COMBAT);
    owners.put(ModulesConfig.FEATURE_RPG_COMBAT, ModulesConfig.FEATURE_RPG_COMBAT);
    owners.put("duels", ModulesConfig.FEATURE_DUELS);
    owners.put(ModulesConfig.FEATURE_DUELS, ModulesConfig.FEATURE_DUELS);
    owners.put("economy", ModulesConfig.FEATURE_ECONOMY_SHOP);
    owners.put("shop", ModulesConfig.FEATURE_ECONOMY_SHOP);
    owners.put(ModulesConfig.FEATURE_ECONOMY_SHOP, ModulesConfig.FEATURE_ECONOMY_SHOP);
    owners.put("gacha", ModulesConfig.FEATURE_GACHA_BREEDING);
    owners.put("breeding", ModulesConfig.FEATURE_GACHA_BREEDING);
    owners.put(ModulesConfig.FEATURE_GACHA_BREEDING, ModulesConfig.FEATURE_GACHA_BREEDING);
    owners.put("simulator", ModulesConfig.FEATURE_SIMULATOR_PRISON);
    owners.put("prison", ModulesConfig.FEATURE_SIMULATOR_PRISON);
    owners.put(ModulesConfig.FEATURE_SIMULATOR_PRISON, ModulesConfig.FEATURE_SIMULATOR_PRISON);
    owners.put("skyblock", ModulesConfig.FEATURE_SKYBLOCK_SUITE);
    owners.put("autopet", ModulesConfig.FEATURE_SKYBLOCK_SUITE);
    owners.put(ModulesConfig.FEATURE_SKYBLOCK_SUITE, ModulesConfig.FEATURE_SKYBLOCK_SUITE);
    owners.put("editors", ModulesConfig.FEATURE_EDITORS);
    owners.put(ModulesConfig.FEATURE_EDITORS, ModulesConfig.FEATURE_EDITORS);
    return Map.copyOf(owners);
  }

  private static boolean detectFastMiniMessage() {
    try {
      Class.forName(
        "io.github.neoramm.fastminimessage.v2.MiniMessageCompiler",
        false,
        LangManager.class.getClassLoader()
      );
      return true;
    } catch (final ClassNotFoundException ignored) {
      return false;
    }
  }

  private static TemplateCompiler createCompiler() {
    return FAST_MINIMESSAGE_PRESENT ? new FastMiniMessageCompiler() : new AdventureFallbackCompiler();
  }

  interface TemplateCompiler {
    boolean isFastMiniMessage();

    @NotNull CompiledTemplate compile(final @NotNull String template);

    default @NotNull @Unmodifiable List<Component> renderList(
      final @NotNull List<CompiledTemplate> entries,
      final @Nullable Pointered viewer,
      final @NotNull Map<String, String> placeholders
    ) {
      final List<Component> rendered = new ArrayList<>(entries.size());
      if (placeholders.isEmpty()) {
        for (int i = 0, size = entries.size(); i < size; i++) rendered.add(entries.get(i).render(viewer));
      } else {
        for (int i = 0, size = entries.size(); i < size; i++) rendered.add(entries.get(i).render(viewer, placeholders));
      }
      return Collections.unmodifiableList(rendered);
    }
  }

  interface CompiledTemplate {
    @NotNull String raw();

    default @NotNull Component render() {
      return render((Pointered) null);
    }

    @NotNull Component render(final @Nullable Pointered viewer);

    default @NotNull Component render(final @NotNull String k1, final @NotNull String v1) {
      return render(null, k1, v1);
    }

    @NotNull Component render(
      final @Nullable Pointered viewer,
      final @NotNull String k1,
      final @NotNull String v1
    );

    default @NotNull Component render(
      final @NotNull String k1,
      final @NotNull String v1,
      final @NotNull String k2,
      final @NotNull String v2
    ) {
      return render(null, k1, v1, k2, v2);
    }

    @NotNull Component render(
      final @Nullable Pointered viewer,
      final @NotNull String k1,
      final @NotNull String v1,
      final @NotNull String k2,
      final @NotNull String v2
    );

    default @NotNull Component render(final @NotNull Map<String, String> placeholders) {
      return render(null, placeholders);
    }

    @NotNull Component render(
      final @Nullable Pointered viewer,
      final @NotNull Map<String, String> placeholders
    );
  }

  static final class StaticTemplate implements CompiledTemplate {

    private final String raw;
    private final Component component;

    StaticTemplate(final String raw, final Component component) {
      this.raw = raw;
      this.component = component;
    }

    @Override
    public @NotNull String raw() {
      return raw;
    }

    @Override
    public @NotNull Component render(final @Nullable Pointered viewer) {
      return component;
    }

    @Override
    public @NotNull Component render(
      final @Nullable Pointered viewer,
      final @NotNull String k1,
      final @NotNull String v1
    ) {
      return component;
    }

    @Override
    public @NotNull Component render(
      final @Nullable Pointered viewer,
      final @NotNull String k1,
      final @NotNull String v1,
      final @NotNull String k2,
      final @NotNull String v2
    ) {
      return component;
    }

    @Override
    public @NotNull Component render(
      final @Nullable Pointered viewer,
      final @NotNull Map<String, String> placeholders
    ) {
      return component;
    }
  }

  private static final class AdventureFallbackCompiler implements TemplateCompiler {

    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    @Override
    public boolean isFastMiniMessage() {
      return false;
    }

    @Override
    public @NotNull CompiledTemplate compile(final @NotNull String template) {
      if (template.indexOf('<') < 0) return new StaticTemplate(template, Component.text(template));
      return new AdventureDynamicTemplate(template, miniMessage);
    }
  }

  private static final class AdventureDynamicTemplate implements CompiledTemplate {

    private final String raw;
    private final MiniMessage miniMessage;
    private final Component noArgs;

    private AdventureDynamicTemplate(final String raw, final MiniMessage miniMessage) {
      this.raw = raw;
      this.miniMessage = miniMessage;
      this.noArgs = miniMessage.deserialize(raw);
    }

    @Override
    public @NotNull String raw() {
      return raw;
    }

    @Override
    public @NotNull Component render(final @Nullable Pointered viewer) {
      if (viewer == null) return noArgs;
      final String viewerName = viewer.get(Identity.NAME).orElse(null);
      if (viewerName == null) return miniMessage.deserialize(raw, viewer);
      return miniMessage.deserialize(
        raw,
        viewer,
        Placeholder.unparsed("player", viewerName),
        Placeholder.unparsed("name", viewerName)
      );
    }

    @Override
    public @NotNull Component render(
      final @Nullable Pointered viewer,
      final @NotNull String k1,
      final @NotNull String v1
    ) {
      if (viewer == null) return miniMessage.deserialize(raw, Placeholder.unparsed(k1, v1));
      final String viewerName = viewer.get(Identity.NAME).orElse(null);
      if (viewerName == null) return miniMessage.deserialize(raw, viewer, Placeholder.unparsed(k1, v1));
      return miniMessage.deserialize(
        raw,
        viewer,
        Placeholder.unparsed(k1, v1),
        Placeholder.unparsed("player", viewerName),
        Placeholder.unparsed("name", viewerName)
      );
    }

    @Override
    public @NotNull Component render(
      final @Nullable Pointered viewer,
      final @NotNull String k1,
      final @NotNull String v1,
      final @NotNull String k2,
      final @NotNull String v2
    ) {
      if (viewer == null) {
        return miniMessage.deserialize(raw, Placeholder.unparsed(k1, v1), Placeholder.unparsed(k2, v2));
      }
      final String viewerName = viewer.get(Identity.NAME).orElse(null);
      if (viewerName == null) {
        return miniMessage.deserialize(raw, viewer, Placeholder.unparsed(k1, v1), Placeholder.unparsed(k2, v2));
      }
      return miniMessage.deserialize(
        raw,
        viewer,
        Placeholder.unparsed(k1, v1),
        Placeholder.unparsed(k2, v2),
        Placeholder.unparsed("player", viewerName),
        Placeholder.unparsed("name", viewerName)
      );
    }

    @Override
    public @NotNull Component render(
      final @Nullable Pointered viewer,
      final @NotNull Map<String, String> placeholders
    ) {
      if (placeholders.isEmpty()) return render(viewer);
      final String viewerName = viewer == null ? null : viewer.get(Identity.NAME).orElse(null);
      final int extra = viewerName == null ? 0 : 2;
      final TagResolver[] resolvers = new TagResolver[placeholders.size() + extra];
      int index = 0;
      for (final Map.Entry<String, String> entry : placeholders.entrySet()) {
        resolvers[index++] = Placeholder.unparsed(entry.getKey(), entry.getValue());
      }
      if (viewerName != null) {
        resolvers[index++] = Placeholder.unparsed("player", viewerName);
        resolvers[index] = Placeholder.unparsed("name", viewerName);
      }
      return viewer == null
        ? miniMessage.deserialize(raw, resolvers)
        : miniMessage.deserialize(raw, viewer, resolvers);
    }
  }

  private record LocaleBundle(
    Map<String, CompiledTemplate> scalars,
    Map<String, List<CompiledTemplate>> lists
  ) {
    private static final LocaleBundle EMPTY = new LocaleBundle(Map.of(), Map.of());
  }

  private record LocaleState(
    Map<String, LocaleBundle> locales,
    Map<String, String> aliases
  ) {
    private static final LocaleState EMPTY = new LocaleState(Map.of(), Map.of());
  }

  /**
   * Opaque immutable snapshot of loaded language bundles used to roll back failed hot reloads.
   */
  @ApiStatus.Internal
  public static final class LocaleSnapshot {

    private final String defaultLocale;
    private final LocaleState state;

    private LocaleSnapshot(final String defaultLocale, final LocaleState state) {
      this.defaultLocale = defaultLocale;
      this.state = state;
    }
  }
}
