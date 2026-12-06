package dev.emberclient.core.settings;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * A validated, typed setting that can be rendered by any game-version adapter.
 * The shared core does not depend on Minecraft GUI classes.
 */
public final class Setting<T> {
    private final String id;
    private final String label;
    private final String description;
    private final Class<T> valueType;
    private final T defaultValue;
    private final Predicate<? super T> validator;
    private T value;

    public Setting(
            String id,
            String label,
            String description,
            Class<T> valueType,
            T defaultValue,
            Predicate<? super T> validator
    ) {
        this.id = requireText(id, "id");
        this.label = requireText(label, "label");
        this.description = requireText(description, "description");
        this.valueType = Objects.requireNonNull(valueType, "valueType");
        this.validator = Objects.requireNonNull(validator, "validator");
        this.defaultValue = validate(defaultValue);
        this.value = this.defaultValue;
    }

    public String id() { return id; }
    public String label() { return label; }
    public String description() { return description; }
    public Class<T> valueType() { return valueType; }
    public T defaultValue() { return defaultValue; }

    public synchronized T value() {
        return value;
    }

    public synchronized void setValue(T newValue) {
        value = validate(newValue);
    }

    public synchronized void reset() {
        value = defaultValue;
    }

    public synchronized boolean isDefault() {
        return Objects.equals(value, defaultValue);
    }

    private T validate(Object candidate) {
        if (!valueType.isInstance(candidate)) {
            throw new IllegalArgumentException("Setting " + id + " requires "
                    + valueType.getSimpleName());
        }
        T typedValue = valueType.cast(candidate);
        if (!validator.test(typedValue)) {
            throw new IllegalArgumentException("Invalid value for setting " + id);
        }
        return typedValue;
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }
}
