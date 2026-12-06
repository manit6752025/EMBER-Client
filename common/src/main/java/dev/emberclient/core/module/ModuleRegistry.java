package dev.emberclient.core.module;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Ordered registry used by the GUI, HUD and configuration layer. */
public final class ModuleRegistry {
    private final Map<String, Module> modules = new LinkedHashMap<>();

    public void register(Module module) {
        Objects.requireNonNull(module, "module");
        Module previous = modules.putIfAbsent(module.id(), module);
        if (previous != null) {
            throw new IllegalArgumentException("Duplicate module id: " + module.id());
        }
    }

    public Optional<Module> find(String id) {
        return Optional.ofNullable(modules.get(id));
    }

    public Collection<Module> all() {
        return Collections.unmodifiableCollection(modules.values());
    }

    public Collection<Module> inCategory(ModuleCategory category) {
        Objects.requireNonNull(category, "category");
        return modules.values().stream()
                .filter(module -> module.category() == category)
                .toList();
    }
}
