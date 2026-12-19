package dev.emberclient.core.settings;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class Setting<T> {
    private final String id, label;
    private final Class<T> type;
    private final T defaultValue;
    private final Predicate<? super T> validator;
    private final Consumer<? super T> onChange;
    private final Double min, max;
    private T value;

    private Setting(String id, String label, Class<T> type, T def,
                    Predicate<? super T> validator, Consumer<? super T> onChange, Double min, Double max) {
        this.id = id; this.label = label; this.type = type;
        this.validator = validator; this.onChange = onChange; this.min = min; this.max = max;
        this.defaultValue = validate(def); this.value = this.defaultValue;
    }

    public static Setting<Boolean> bool(String id, String label, boolean def) {
        return new Setting<>(id, label, Boolean.class, def, v -> true, null, null, null);
    }

    public static Setting<Double> number(String id, String label, double def, double min, double max) {
        return new Setting<>(id, label, Double.class, def, v -> v >= min && v <= max, null, min, max);
    }

    public static Setting<String> string(String id, String label, String def) {
        return new Setting<>(id, label, String.class, def, v -> true, null, null, null);
    }

    public static <E extends Enum<E>> Setting<E> choice(String id, String label, E def) {
        return new Setting<>(id, label, def.getDeclaringClass(), def, v -> true, null, null, null);
    }

    public String id() { return id; }
    public String label() { return label; }
    public Class<T> type() { return type; }
    public Double min() { return min; }
    public Double max() { return max; }
    public synchronized T value() { return value; }

    public synchronized void set(T next) {
        T validated = validate(next);
        if (Objects.equals(validated, value)) return;
        value = validated;
        if (onChange != null) onChange.accept(validated);
    }

    public synchronized void reset() { set(defaultValue); }

    private T validate(Object candidate) {
        if (!type.isInstance(candidate)) throw new IllegalArgumentException(id + " needs " + type.getSimpleName());
        T typed = type.cast(candidate);
        if (!validator.test(typed)) throw new IllegalArgumentException("bad value for " + id);
        return typed;
    }
}
