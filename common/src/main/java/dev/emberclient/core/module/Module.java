package dev.emberclient.core.module;

import java.util.Objects;

/**
 * Base class for opt-in client modules.
 *
 * Modules default to disabled. Implementations must keep their behavior within
 * the permissions and rules of the world or server being used.
 */
public abstract class Module {
    private final String id;
    private final String displayName;
    private final String description;
    private final ModuleCategory category;
    private boolean enabled;

    protected Module(
            String id,
            String displayName,
            String description,
            ModuleCategory category
    ) {
        this.id = requireText(id, "id");
        this.displayName = requireText(displayName, "displayName");
        this.description = requireText(description, "description");
        this.category = Objects.requireNonNull(category, "category");
    }

    public final String id() { return id; }
    public final String displayName() { return displayName; }
    public final String description() { return description; }
    public final ModuleCategory category() { return category; }
    public final boolean isEnabled() { return enabled; }

    public final void setEnabled(boolean value) {
        if (enabled == value) return;
        if (value) {
            onEnable();
            enabled = true;
        } else {
            try {
                onDisable();
            } finally {
                enabled = false;
            }
        }
    }

    protected void onEnable() { }
    protected void onDisable() { }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isBlank()) throw new IllegalArgumentException(field + " must not be blank");
        return value;
    }
}
