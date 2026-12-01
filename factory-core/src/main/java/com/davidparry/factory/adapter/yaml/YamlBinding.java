package com.davidparry.factory.adapter.yaml;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;

import org.springframework.boot.context.properties.bind.BindException;
import org.springframework.boot.context.properties.bind.BindHandler;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.bind.DataObjectPropertyName;
import org.springframework.boot.context.properties.bind.UnboundConfigurationPropertiesException;
import org.springframework.boot.context.properties.bind.handler.NoUnboundElementsBindHandler;
import org.springframework.boot.context.properties.source.ConfigurationProperty;
import org.springframework.boot.context.properties.source.ConfigurationPropertyName;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.core.ResolvableType;
import org.springframework.core.convert.ConversionService;
import org.springframework.core.convert.ConverterNotFoundException;

/**
 * Binds parsed YAML onto records with Boot's {@link Binder}, the way {@code application.yml} is
 * bound: relaxed names, so {@code read-all}, {@code read_all} and {@code readAll} are one key;
 * Boot's conversions, so an enum is read regardless of case or dashes; and no key left unbound, so
 * a misspelt key fails instead of being ignored. Scalars are bound from their text, so {@code 1.5}
 * is not a whole number.
 */
public final class YamlBinding {

    /** What did not bind, for the caller to say in its own words. */
    public sealed interface Problem permits Unknown, NotAMapping, Invalid {
    }

    /** {@code keys} under {@code block} that nothing reads; {@code block} is empty at the top. */
    public record Unknown(String block, List<String> keys, List<String> allowed) implements Problem {
    }

    /** {@code key} holds a value where a mapping of keys belongs. */
    public record NotAMapping(String key) implements Problem {
    }

    /** {@code value} under {@code key} is not {@code expected}, such as "a whole number". */
    public record Invalid(String key, Object value, String expected) implements Problem {
    }

    private YamlBinding() {
    }

    public static <T> Optional<T> bind(Map<?, ?> yaml, String root, Class<T> type,
            Function<Problem, ? extends RuntimeException> refused) {
        return bind(yaml, root, type, ApplicationConversionService.getSharedInstance(), refused);
    }

    /**
     * Binds what {@code yaml} holds under {@code root} ({@code ""} for all of it) onto {@code type};
     * empty when nothing is set there.
     */
    public static <T> Optional<T> bind(Map<?, ?> yaml, String root, Class<T> type, ConversionService conversions,
            Function<Problem, ? extends RuntimeException> refused) {
        Map<String, Object> flat = new LinkedHashMap<>();
        yaml.forEach((key, value) -> flatten(String.valueOf(key), value, flat));
        Binder binder = new Binder(List.of(new MapConfigurationPropertySource(flat)), null, conversions);
        ConfigurationPropertyName name = ConfigurationPropertyName.of(root);
        try {
            return Optional.ofNullable(binder.bind(name, Bindable.of(type),
                    new NoUnboundElementsBindHandler(BindHandler.DEFAULT)).orElse(null));
        }
        catch (BindException ex) {
            throw refused.apply(problem(ex, type, name));
        }
    }

    /** "a, b or c". */
    public static String either(Collection<String> words) {
        List<String> list = List.copyOf(words);
        if (list.size() < 2) {
            return String.join("", list);
        }
        return String.join(", ", list.subList(0, list.size() - 1)) + " or " + list.getLast();
    }

    private static void flatten(String key, Object value, Map<String, Object> flat) {
        switch (value) {
            case null -> {
            }
            case Map<?, ?> map -> map.forEach((child, nested) -> flatten(key + "." + child, nested, flat));
            case List<?> list -> {
                for (int i = 0; i < list.size(); i++) {
                    flatten(key + "[" + i + "]", list.get(i), flat);
                }
            }
            default -> flat.put(key, value.toString());
        }
    }

    private static Problem problem(BindException ex, Class<?> type, ConfigurationPropertyName root) {
        if (ex.getCause() instanceof UnboundConfigurationPropertiesException unbound) {
            return unknown(unbound.getUnboundProperties(), type, root);
        }
        Class<?> target = ex.getTarget().getType().resolve(Object.class);
        if (ex.getCause() instanceof ConverterNotFoundException && target.isRecord()) {
            return new NotAMapping(ex.getName().toString());
        }
        ConfigurationProperty property = ex.getProperty();
        return new Invalid(ex.getName().toString(), property == null ? null : property.getValue(), expected(target));
    }

    /** The first block, in name order, with keys nothing reads, and the keys it does read. */
    private static Unknown unknown(Set<ConfigurationProperty> unbound, Class<?> type, ConfigurationPropertyName root) {
        Map<String, Set<String>> keys = new TreeMap<>();
        Map<String, List<String>> allowed = new HashMap<>();
        for (ConfigurationProperty property : unbound) {
            ConfigurationPropertyName name = property.getName();
            ResolvableType current = ResolvableType.forClass(type);
            int element = root.getNumberOfElements();
            while (element < name.getNumberOfElements() - 1) {
                ResolvableType next = descend(current, name, element);
                if (next == null) {
                    break;
                }
                current = next;
                element++;
            }
            String block = name.chop(element).toString();
            keys.computeIfAbsent(block, ignored -> new TreeSet<>())
                    .add(name.getElement(element, ConfigurationPropertyName.Form.ORIGINAL));
            allowed.putIfAbsent(block, components(current));
        }
        Map.Entry<String, Set<String>> first = keys.entrySet().iterator().next();
        return new Unknown(first.getKey(), List.copyOf(first.getValue()), allowed.get(first.getKey()));
    }

    /** The type {@code name}'s element {@code index} holds inside {@code type}; null when it holds none. */
    private static ResolvableType descend(ResolvableType type, ConfigurationPropertyName name, int index) {
        if (name.isNumericIndex(index)) {
            ResolvableType collection = type.asCollection();
            return collection == ResolvableType.NONE ? null : collection.getGeneric(0);
        }
        Class<?> raw = type.resolve();
        if (raw == null || !raw.isRecord()) {
            return null;
        }
        String element = relaxed(name.getElement(index, ConfigurationPropertyName.Form.ORIGINAL));
        return Arrays.stream(raw.getRecordComponents())
                .filter(component -> relaxed(component.getName()).equals(element))
                .findFirst()
                .map(component -> ResolvableType.forType(component.getGenericType()))
                .orElse(null);
    }

    private static List<String> components(ResolvableType type) {
        Class<?> raw = type.resolve();
        if (raw == null || !raw.isRecord()) {
            return List.of();
        }
        return Arrays.stream(raw.getRecordComponents()).map(RecordComponent::getName)
                .map(DataObjectPropertyName::toDashedForm).toList();
    }

    private static String relaxed(String name) {
        return name.replaceAll("[^A-Za-z0-9]", "").toLowerCase(Locale.ROOT);
    }

    private static String expected(Class<?> target) {
        if (target == Integer.class || target == int.class || target == Long.class || target == long.class) {
            return "a whole number";
        }
        if (Number.class.isAssignableFrom(target) || target == double.class || target == float.class) {
            return "a number";
        }
        if (target == Boolean.class || target == boolean.class) {
            return "true or false";
        }
        if (target.isEnum()) {
            return "one of " + either(Arrays.stream(target.getEnumConstants())
                    .map(constant -> ((Enum<?>) constant).name().toLowerCase(Locale.ROOT).replace('_', '-'))
                    .toList());
        }
        return target.isRecord() ? "a mapping" : "a " + target.getSimpleName();
    }
}
