package io.github.neoramm.deltapets.core.config;

import io.github.neoramm.triggerengine.core.config.ConfigNode;
import io.github.neoramm.triggerengine.core.config.NodeKind;
import io.github.neoramm.triggerengine.core.config.SourcePosition;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.error.MarkedYAMLException;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.events.AliasEvent;
import org.yaml.snakeyaml.events.CollectionEndEvent;
import org.yaml.snakeyaml.events.CollectionStartEvent;
import org.yaml.snakeyaml.events.DocumentEndEvent;
import org.yaml.snakeyaml.events.DocumentStartEvent;
import org.yaml.snakeyaml.events.Event;
import org.yaml.snakeyaml.events.MappingEndEvent;
import org.yaml.snakeyaml.events.MappingStartEvent;
import org.yaml.snakeyaml.events.ScalarEvent;
import org.yaml.snakeyaml.events.SequenceEndEvent;
import org.yaml.snakeyaml.events.SequenceStartEvent;
import org.yaml.snakeyaml.events.StreamEndEvent;
import org.yaml.snakeyaml.events.StreamStartEvent;
import org.yaml.snakeyaml.nodes.NodeId;
import org.yaml.snakeyaml.nodes.Tag;
import org.yaml.snakeyaml.resolver.Resolver;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

final class YamlStreamReader {

    private static final int MAX_DEPTH = 64;
    private static final Resolver SCALAR_RESOLVER = new Resolver();

    private YamlStreamReader() {
    }

    static @NotNull List<Path> collectYamlFiles(final @NotNull Path directory, final @NotNull String label) {
        final List<Path> files = new ArrayList<>();
        try (final DirectoryStream<Path> stream = Files.newDirectoryStream(directory)) {
            for (final Path path : stream) {
                if (!Files.isRegularFile(path)) continue;
                final String name = path.getFileName().toString();
                if (name.endsWith(".yml") || name.endsWith(".yaml")) files.add(path);
            }
        } catch (final IOException e) {
            throw new UncheckedIOException("Failed to list " + label + " files in " + directory, e);
        }
        files.sort(Comparator.comparing(path -> path.getFileName().toString()));
        return files;
    }

    static @NotNull String stripYamlExtension(final @NotNull String fileName) {
        if (fileName.endsWith(".yaml")) return fileName.substring(0, fileName.length() - 5);
        if (fileName.endsWith(".yml")) return fileName.substring(0, fileName.length() - 4);
        return fileName;
    }

    @FunctionalInterface
    interface SectionPredicate {
        boolean shouldParse(final @Nullable String parentSection, final @NotNull String key);
    }

    static @NotNull YamlMap loadFile(final @NotNull Path file) {
        Objects.requireNonNull(file, "file");
        final String name = file.getFileName().toString();
        try (final Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return parseMap(name, reader);
        } catch (final IOException e) {
            throw new UncheckedIOException("Failed to read YAML file " + file, e);
        }
    }

    static @NotNull YamlMap parseMap(final @NotNull String sourceName, final @NotNull Reader reader) {
        return parseSelectiveMap(sourceName, reader, null, null, null);
    }

    static @NotNull YamlMap parseSelectiveMap(
            final @NotNull String sourceName,
            final @NotNull Reader reader,
            final @Nullable SectionPredicate topFilter,
            final @Nullable SectionPredicate nestedFilter,
            final @Nullable Set<String> skippedCollector
    ) {
        return parseSelectiveMap(sourceName, reader, topFilter, nestedFilter, skippedCollector, null, null);
    }

    static @NotNull YamlMap parseSelectiveMap(
            final @NotNull String sourceName,
            final @NotNull Reader reader,
            final @Nullable SectionPredicate topFilter,
            final @Nullable SectionPredicate nestedFilter,
            final @Nullable Set<String> skippedCollector,
            final @Nullable Set<String> configNodeKeys,
            final @Nullable Map<String, ConfigNode> capturedNodes
    ) {
        Objects.requireNonNull(sourceName, "sourceName");
        Objects.requireNonNull(reader, "reader");
        final LoaderOptions options = new LoaderOptions();
        options.setMaxAliasesForCollections(25);
        options.setAllowRecursiveKeys(false);
        final Yaml yaml = new Yaml(new SafeConstructor(options));
        try {
            final Iterator<Event> events = yaml.parse(reader).iterator();
            if (!advanceToDocumentRoot(events)) return YamlMap.EMPTY;
            final Event rootEvent = nextEvent(events, sourceName);
            if (rootEvent instanceof DocumentEndEvent || rootEvent instanceof StreamEndEvent) return YamlMap.EMPTY;
            if (rootEvent instanceof ScalarEvent scalar && isNullScalar(scalar)) return YamlMap.EMPTY;
            if (!(rootEvent instanceof MappingStartEvent)) {
                throw new IllegalArgumentException(
                        "Expected root YAML mapping in " + sourceName + " at line " + lineOf(rootEvent)
                );
            }
            return readRootMapping(
                    sourceName,
                    events,
                    topFilter,
                    nestedFilter,
                    skippedCollector,
                    configNodeKeys,
                    capturedNodes
            );
        } catch (final MarkedYAMLException e) {
            final Mark mark = e.getProblemMark() != null ? e.getProblemMark() : e.getContextMark();
            final int line = mark == null ? -1 : mark.getLine() + 1;
            throw new IllegalArgumentException(
                    "Invalid YAML in " + sourceName + " at line " + line + ": " + e.getProblem(),
                    e
            );
        } catch (final YAMLException e) {
            throw new IllegalArgumentException("Invalid YAML in " + sourceName + ": " + e.getMessage(), e);
        }
    }

    private static boolean advanceToDocumentRoot(final Iterator<Event> events) {
        while (events.hasNext()) {
            final Event event = events.next();
            if (event instanceof StreamStartEvent) continue;
            if (event instanceof StreamEndEvent) return false;
            if (event instanceof DocumentStartEvent) return true;
        }
        return false;
    }

    private static YamlMap readRootMapping(
            final String sourceName,
            final Iterator<Event> events,
            final @Nullable SectionPredicate topFilter,
            final @Nullable SectionPredicate nestedFilter,
            final @Nullable Set<String> skippedCollector,
            final @Nullable Set<String> configNodeKeys,
            final @Nullable Map<String, ConfigNode> capturedNodes
    ) {
        final Map<String, Object> entries = new LinkedHashMap<>();
        while (events.hasNext()) {
            final Event keyEvent = events.next();
            if (keyEvent instanceof MappingEndEvent) break;
            final String key = readKey(keyEvent, sourceName);
            if (topFilter != null && !topFilter.shouldParse(null, key)) {
                skipValue(events, sourceName);
                if (skippedCollector != null) skippedCollector.add(key);
                continue;
            }
            if (configNodeKeys != null && capturedNodes != null && configNodeKeys.contains(key)) {
                final ConfigNode node = readConfigNode(sourceName, key, events, 1);
                capturedNodes.put(key, node);
                continue;
            }
            if (nestedFilter != null) {
                final Event valueStart = nextEvent(events, sourceName);
                if (valueStart instanceof MappingStartEvent) {
                    entries.put(
                            key,
                            readFilteredNestedMapping(sourceName, key, events, nestedFilter, skippedCollector)
                    );
                    continue;
                }
                entries.put(key, readValueFromEvent(valueStart, sourceName, events, 1));
                continue;
            }
            entries.put(key, readValue(sourceName, events, 1));
        }
        return entries.isEmpty() ? YamlMap.EMPTY : new YamlMap(Collections.unmodifiableMap(entries));
    }

    private static YamlMap readFilteredNestedMapping(
            final String sourceName,
            final String parentSection,
            final Iterator<Event> events,
            final SectionPredicate nestedFilter,
            final @Nullable Set<String> skippedCollector
    ) {
        final Map<String, Object> entries = new LinkedHashMap<>();
        while (events.hasNext()) {
            final Event keyEvent = events.next();
            if (keyEvent instanceof MappingEndEvent) break;
            final String key = readKey(keyEvent, sourceName);
            if (!nestedFilter.shouldParse(parentSection, key)) {
                skipValue(events, sourceName);
                if (skippedCollector != null) skippedCollector.add(parentSection + "." + key);
                continue;
            }
            entries.put(key, readValue(sourceName, events, 2));
        }
        return entries.isEmpty() ? YamlMap.EMPTY : new YamlMap(Collections.unmodifiableMap(entries));
    }

    private static @Nullable Object readValue(
            final String sourceName,
            final Iterator<Event> events,
            final int depth
    ) {
        return readValueFromEvent(nextEvent(events, sourceName), sourceName, events, depth);
    }

    private static @Nullable Object readValueFromEvent(
            final Event event,
            final String sourceName,
            final Iterator<Event> events,
            final int depth
    ) {
        if (depth > MAX_DEPTH) {
            throw new IllegalArgumentException(
                    "YAML nesting depth exceeds " + MAX_DEPTH + " in " + sourceName + " at line " + lineOf(event)
            );
        }
        if (event instanceof ScalarEvent scalar) return parseScalar(scalar);
        if (event instanceof MappingStartEvent) return readMapping(sourceName, events, depth);
        if (event instanceof SequenceStartEvent) return readSequence(sourceName, events, depth);
        if (event instanceof AliasEvent alias) {
            throw new IllegalArgumentException(
                    "YAML aliases are not supported in " + sourceName + " at line " + lineOf(alias)
            );
        }
        throw new IllegalArgumentException(
                "Unexpected YAML event " + event.getEventId() + " in " + sourceName + " at line " + lineOf(event)
        );
    }

    private static YamlMap readMapping(final String sourceName, final Iterator<Event> events, final int depth) {
        final Map<String, Object> entries = new LinkedHashMap<>();
        while (events.hasNext()) {
            final Event keyEvent = events.next();
            if (keyEvent instanceof MappingEndEvent) break;
            final String key = readKey(keyEvent, sourceName);
            entries.put(key, readValue(sourceName, events, depth + 1));
        }
        return entries.isEmpty() ? YamlMap.EMPTY : new YamlMap(Collections.unmodifiableMap(entries));
    }

    private static List<Object> readSequence(final String sourceName, final Iterator<Event> events, final int depth) {
        final List<Object> items = new ArrayList<>();
        while (events.hasNext()) {
            final Event event = events.next();
            if (event instanceof SequenceEndEvent) break;
            items.add(readValueFromEvent(event, sourceName, events, depth + 1));
        }
        return items.isEmpty() ? List.of() : Collections.unmodifiableList(items);
    }

    private static ConfigNode readConfigNode(
            final String sourceName,
            final String path,
            final Iterator<Event> events,
            final int depth
    ) {
        return readConfigNodeFromEvent(nextEvent(events, sourceName), sourceName, path, events, depth);
    }

    private static ConfigNode readConfigNodeFromEvent(
            final Event event,
            final String sourceName,
            final String path,
            final Iterator<Event> events,
            final int depth
    ) {
        final SourcePosition position = SourcePosition.of(sourceName, path, lineOf(event));
        if (depth > MAX_DEPTH) {
            throw new IllegalArgumentException(
                    "YAML nesting depth exceeds " + MAX_DEPTH + " in " + sourceName + " at line " + lineOf(event)
            );
        }
        if (event instanceof MappingStartEvent) {
            final Map<String, ConfigNode> children = new LinkedHashMap<>();
            while (events.hasNext()) {
                final Event keyEvent = events.next();
                if (keyEvent instanceof MappingEndEvent) break;
                final String key = readKey(keyEvent, sourceName);
                final String childPath = path.isEmpty() ? key : path + "." + key;
                children.put(key, readConfigNode(sourceName, childPath, events, depth + 1));
            }
            return new SimpleConfigNode(position, NodeKind.MAP, null, Collections.unmodifiableMap(children), List.of());
        }
        if (event instanceof SequenceStartEvent) {
            final List<ConfigNode> elements = new ArrayList<>();
            int index = 0;
            while (events.hasNext()) {
                final Event elementEvent = events.next();
                if (elementEvent instanceof SequenceEndEvent) break;
                final String elementPath = path + "[" + index + "]";
                elements.add(readConfigNodeFromEvent(elementEvent, sourceName, elementPath, events, depth + 1));
                index++;
            }
            return new SimpleConfigNode(position, NodeKind.LIST, null, Map.of(), List.copyOf(elements));
        }
        if (event instanceof ScalarEvent scalar) {
            if (isNullScalar(scalar)) {
                return new SimpleConfigNode(position, NodeKind.EMPTY, null, Map.of(), List.of());
            }
            return new SimpleConfigNode(position, NodeKind.SCALAR, scalar.getValue(), Map.of(), List.of());
        }
        throw new IllegalArgumentException(
                "Unexpected YAML event " + event.getEventId() + " in " + sourceName + " at line " + lineOf(event)
        );
    }

    private static void skipValue(final Iterator<Event> events, final String sourceName) {
        final Event first = nextEvent(events, sourceName);
        if (!(first instanceof CollectionStartEvent)) return;
        int depth = 1;
        while (depth > 0 && events.hasNext()) {
            final Event next = events.next();
            if (next instanceof CollectionStartEvent) depth++;
            else if (next instanceof CollectionEndEvent) depth--;
        }
    }

    private static String readKey(final Event keyEvent, final String sourceName) {
        if (!(keyEvent instanceof ScalarEvent scalar)) {
            throw new IllegalArgumentException(
                    "Expected scalar mapping key in " + sourceName + " at line " + lineOf(keyEvent)
            );
        }
        return scalar.getValue();
    }

    private static Event nextEvent(final Iterator<Event> events, final String sourceName) {
        if (!events.hasNext()) throw new IllegalArgumentException("Unexpected end of YAML stream in " + sourceName);
        return events.next();
    }

    private static boolean isNullScalar(final ScalarEvent scalar) {
        final String tag = scalar.getTag();
        if (Tag.NULL.getValue().equals(tag)) return true;
        if (!scalar.isPlain()) return false;
        final String value = scalar.getValue();
        return value.isEmpty() || "~".equals(value) || "null".equalsIgnoreCase(value);
    }

    private static @Nullable Object parseScalar(final ScalarEvent scalar) {
        if (isNullScalar(scalar)) return null;
        final String value = scalar.getValue();
        final String explicitTag = scalar.getTag();
        final Tag tag = explicitTag != null
                ? new Tag(explicitTag)
                : SCALAR_RESOLVER.resolve(NodeId.scalar, value, scalar.isPlain());
        if (Tag.NULL.equals(tag)) return null;
        if (Tag.BOOL.equals(tag)) return parseYamlBoolean(value);
        if (Tag.INT.equals(tag)) {
            final Long parsed = tryParseLong(value);
            if (parsed != null) {
                return parsed >= Integer.MIN_VALUE && parsed <= Integer.MAX_VALUE ? parsed.intValue() : parsed;
            }
        }
        if (Tag.FLOAT.equals(tag)) {
            final Double parsed = tryParseDouble(value);
            if (parsed != null) return parsed;
        }
        return value;
    }

    private static Boolean parseYamlBoolean(final String raw) {
        final String lower = raw.toLowerCase(Locale.ROOT);
        return switch (lower) {
            case "true", "yes", "on", "y" -> Boolean.TRUE;
            case "false", "no", "off", "n" -> Boolean.FALSE;
            default -> throw new IllegalArgumentException("Invalid boolean value: " + raw);
        };
    }

    private static @Nullable Long tryParseLong(final String raw) {
        try {
            return Long.decode(raw.replace("_", ""));
        } catch (final NumberFormatException ignored) {
            return null;
        }
    }

    private static @Nullable Double tryParseDouble(final String raw) {
        final String normalized = raw.replace("_", "");
        if (".inf".equalsIgnoreCase(normalized) || "+.inf".equalsIgnoreCase(normalized)) {
            return Double.POSITIVE_INFINITY;
        }
        if ("-.inf".equalsIgnoreCase(normalized)) return Double.NEGATIVE_INFINITY;
        if (".nan".equalsIgnoreCase(normalized)) return Double.NaN;
        try {
            return Double.valueOf(normalized);
        } catch (final NumberFormatException ignored) {
            return null;
        }
    }

    private static int lineOf(final Event event) {
        final Mark mark = event.getStartMark();
        return mark == null ? -1 : mark.getLine() + 1;
    }

    private static final class SimpleConfigNode implements ConfigNode {

        private final SourcePosition position;
        private final NodeKind kind;
        private final @Nullable String text;
        private final Map<String, ConfigNode> children;
        private final List<ConfigNode> elements;
        private volatile @Nullable List<String> cachedKeys;

        private SimpleConfigNode(
                final SourcePosition position,
                final NodeKind kind,
                final @Nullable String text,
                final Map<String, ConfigNode> children,
                final List<ConfigNode> elements
        ) {
            this.position = position;
            this.kind = kind;
            this.text = text;
            this.children = children;
            this.elements = elements;
        }

        @Override
        public @NotNull String path() {
            return position.path();
        }

        @Override
        public @NotNull SourcePosition position() {
            return position;
        }

        @Override
        public @NotNull NodeKind kind() {
            return kind;
        }

        @Override
        public @Nullable ConfigNode get(final @NotNull String key) {
            return children.get(key);
        }

        @Override
        public @NotNull List<String> keys() {
            List<String> keys = cachedKeys;
            if (keys == null) {
                keys = List.copyOf(children.keySet());
                cachedKeys = keys;
            }
            return keys;
        }

        @Override
        public @NotNull List<ConfigNode> elements() {
            return elements;
        }

        @Override
        public @Nullable String text() {
            return text;
        }
    }

    static final class YamlMap {

        static final YamlMap EMPTY = new YamlMap(Map.of());

        private final Map<String, Object> raw;

        YamlMap(final Map<String, Object> raw) {
            this.raw = raw;
        }

        boolean isEmpty() {
            return raw.isEmpty();
        }

        boolean contains(final String key) {
            return raw.containsKey(key);
        }

        @Nullable Object raw(final String key) {
            return raw.get(key);
        }

        Map<String, Object> rawMap() {
            return raw;
        }

        @Nullable YamlMap section(final String key) {
            final Object value = raw.get(key);
            if (value == null) return null;
            if (value instanceof final YamlMap map) return map;
            throw new IllegalArgumentException("Expected mapping for key '" + key + "'");
        }

        @NotNull YamlMap sectionOrEmpty(final String key) {
            final YamlMap map = section(key);
            return map == null ? EMPTY : map;
        }

        @Nullable String optionalString(final String key) {
            final Object value = raw.get(key);
            if (value == null) return null;
            if (value instanceof YamlMap || value instanceof List<?>) {
                throw new IllegalArgumentException("Expected scalar string for key '" + key + "'");
            }
            return String.valueOf(value);
        }

        @NotNull String string(final String key, final @NotNull String defaultValue) {
            final String value = optionalString(key);
            return value == null ? defaultValue : value;
        }

        @NotNull String requireNonBlankString(final String key) {
            final String value = optionalString(key);
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException("Missing or blank required key '" + key + "'");
            }
            return value;
        }

        boolean bool(final String key, final boolean defaultValue) {
            final Object value = raw.get(key);
            if (value == null) return defaultValue;
            if (value instanceof final Boolean bool) return bool;
            if (value instanceof final String text) {
                final String lower = text.trim().toLowerCase(Locale.ROOT);
                if ("true".equals(lower) || "yes".equals(lower) || "on".equals(lower)) return true;
                if ("false".equals(lower) || "no".equals(lower) || "off".equals(lower)) return false;
            }
            throw new IllegalArgumentException("Expected boolean for key '" + key + "' but got: " + value);
        }

        int intValue(final String key, final int defaultValue) {
            final Object value = raw.get(key);
            if (value == null) return defaultValue;
            if (value instanceof final Integer i) return i;
            if (value instanceof final Long l) {
                if (l < Integer.MIN_VALUE || l > Integer.MAX_VALUE) {
                    throw new IllegalArgumentException("Integer out of range for key '" + key + "': " + l);
                }
                return l.intValue();
            }
            if (value instanceof final String text) {
                try {
                    return Integer.parseInt(text.trim());
                } catch (final NumberFormatException e) {
                    throw new IllegalArgumentException("Expected integer for key '" + key + "' but got: " + text, e);
                }
            }
            throw new IllegalArgumentException("Expected integer for key '" + key + "' but got: " + value);
        }

        @Nullable Integer optionalInt(final String key) {
            return raw.containsKey(key) && raw.get(key) != null ? intValue(key, 0) : null;
        }

        long longValue(final String key, final long defaultValue) {
            final Object value = raw.get(key);
            if (value == null) return defaultValue;
            if (value instanceof final Integer i) return i.longValue();
            if (value instanceof final Long l) return l;
            if (value instanceof final String text) {
                try {
                    return Long.parseLong(text.trim());
                } catch (final NumberFormatException e) {
                    throw new IllegalArgumentException("Expected long for key '" + key + "' but got: " + text, e);
                }
            }
            throw new IllegalArgumentException("Expected long for key '" + key + "' but got: " + value);
        }

        double doubleValue(final String key, final double defaultValue) {
            final Object value = raw.get(key);
            if (value == null) return defaultValue;
            if (value instanceof final Number number) return number.doubleValue();
            if (value instanceof final String text) {
                try {
                    return Double.parseDouble(text.trim());
                } catch (final NumberFormatException e) {
                    throw new IllegalArgumentException("Expected number for key '" + key + "' but got: " + text, e);
                }
            }
            throw new IllegalArgumentException("Expected number for key '" + key + "' but got: " + value);
        }

        float floatValue(final String key, final float defaultValue) {
            return (float) doubleValue(key, defaultValue);
        }

        @NotNull List<String> stringList(final String key) {
            final Object value = raw.get(key);
            if (value == null) return List.of();
            if (!(value instanceof final List<?> list)) {
                throw new IllegalArgumentException("Expected list for key '" + key + "'");
            }
            if (list.isEmpty()) return List.of();
            final List<String> result = new ArrayList<>(list.size());
            for (int i = 0; i < list.size(); i++) {
                final Object item = list.get(i);
                if (item == null || item instanceof YamlMap || item instanceof List<?>) {
                    throw new IllegalArgumentException("Expected scalar element in list '" + key + "' at index " + i);
                }
                result.add(String.valueOf(item));
            }
            return List.copyOf(result);
        }

        @NotNull List<Double> doubleList(final String key) {
            final Object value = raw.get(key);
            if (value == null) return List.of();
            if (!(value instanceof final List<?> list)) {
                throw new IllegalArgumentException("Expected numeric list for key '" + key + "'");
            }
            if (list.isEmpty()) return List.of();
            final List<Double> result = new ArrayList<>(list.size());
            for (int i = 0; i < list.size(); i++) {
                final Object item = list.get(i);
                if (item instanceof final Number num) result.add(num.doubleValue());
                else if (item instanceof final String text) {
                    try {
                        result.add(Double.valueOf(text.trim()));
                    } catch (final NumberFormatException e) {
                        throw new IllegalArgumentException("Invalid number in '" + key + "': " + text, e);
                    }
                } else {
                    throw new IllegalArgumentException("Expected numeric element in list '" + key + "'");
                }
            }
            return List.copyOf(result);
        }

        <E extends Enum<E>> @NotNull E enumValue(
                final String key,
                final Class<E> enumType,
                final @NotNull E defaultValue
        ) {
            final String text = optionalString(key);
            if (text == null) return defaultValue;
            return parseEnum(enumType, text, key);
        }

        static <E extends Enum<E>> @NotNull E parseEnum(
                final Class<E> enumType,
                final String raw,
                final String contextKey
        ) {
            final String normalized = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_');
            try {
                return Enum.valueOf(enumType, normalized);
            } catch (final IllegalArgumentException e) {
                throw new IllegalArgumentException(
                        "Invalid " + enumType.getSimpleName() + " value '" + raw + "' for '" + contextKey + "'",
                        e
                );
            }
        }

        static @NotNull Map<String, Object> unwrapRawMap(final YamlMap map) {
            final Map<String, Object> out = new LinkedHashMap<>(map.raw.size());
            for (final Map.Entry<String, Object> entry : map.raw.entrySet()) {
                out.put(entry.getKey(), unwrapValue(entry.getValue()));
            }
            return Collections.unmodifiableMap(out);
        }

        private static @Nullable Object unwrapValue(final @Nullable Object value) {
            if (value instanceof final YamlMap nested) return unwrapRawMap(nested);
            if (value instanceof final List<?> list) {
                final List<Object> copied = new ArrayList<>(list.size());
                for (int i = 0; i < list.size(); i++) copied.add(unwrapValue(list.get(i)));
                return Collections.unmodifiableList(copied);
            }
            return value;
        }
    }
}
