package dev.emberclient.core.module;

import dev.emberclient.core.settings.Setting;
import java.util.*;

public final class ModuleRegistry {
    private final Map<String, Module> modules = new LinkedHashMap<>();

    public void register(Module module) {
        if (modules.putIfAbsent(module.id(), module) != null) {
            throw new IllegalArgumentException("duplicate module id " + module.id());
        }
    }

    public Optional<Module> find(String id) { return Optional.ofNullable(modules.get(id)); }

    public Collection<Module> all() { return Collections.unmodifiableCollection(modules.values()); }

    public List<Module> inCategory(ModuleCategory category) {
        return modules.values().stream()
                .filter(m -> m.category() == category && m.isVisible())
                .toList();
    }

    public void tick() {
        for (Module module : List.copyOf(modules.values())) {
            if (!module.isEnabled()) continue;
            try {
                module.onTick();
            } catch (RuntimeException failure) {
                failure.printStackTrace();
                module.setEnabled(false);
            }
        }
    }

    public void onKeyPress(int key) {
        for (Module module : modules.values()) if (module.key() == key) module.toggle();
    }

    public void disableAll() {
        for (Module module : List.copyOf(modules.values())) module.setEnabled(false);
    }

    public String toYaml() {
        StringBuilder out = new StringBuilder("version: 1\nmodules:\n");
        for (Module module : modules.values()) {
            out.append("  ").append(module.id()).append(":\n")
               .append("    enabled: ").append(module.isEnabled()).append('\n')
               .append("    key: ").append(module.key()).append('\n');
            for (Setting<?> setting : module.settings()) {
                out.append("    ").append(setting.id()).append(": ").append(setting.value()).append('\n');
            }
        }
        return out.toString();
    }

    private static String quoteYamlString(String value) {
        return "'" + value.replace("'", "''") + "'";
    }

    private static String unquoteYamlString(String value) {
        if (value.length() >= 2 && value.startsWith("'") && value.endsWith("'")) {
            return value.substring(1, value.length() - 1).replace("''", "'");
        }
        return value;
    }

    public void loadYaml(List<String> lines) {
        Module current = null;
        for (String raw : lines) {
            if (raw.isBlank() || raw.stripLeading().startsWith("#")) continue;
            if (raw.startsWith("  ") && !raw.startsWith("    ") && raw.trim().endsWith(":")) {
                current = modules.get(raw.trim().substring(0, raw.trim().length() - 1));
            } else if (raw.startsWith("    ") && current != null) {
                int separator = raw.indexOf(':', 4);
                if (separator < 0) continue;
                String field = raw.substring(4, separator).trim();
                String rawValue = raw.substring(separator + 1).trim();
                if (field.equals("enabled")) current.setEnabled(Boolean.parseBoolean(rawValue));
                else if (field.equals("key")) {
                    try { current.setKey(Integer.parseInt(rawValue)); } catch (NumberFormatException ignored) { }
                } else {
                    for (Setting<?> setting : current.settings()) {
                        if (setting.id().equals(field)) { apply(setting, rawValue); break; }
                    }
                }
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void apply(Setting setting, String rawValue) {
        try {
            if (setting.type() == Boolean.class) setting.set(Boolean.parseBoolean(rawValue));
            else if (setting.type() == Double.class) setting.set(Double.parseDouble(rawValue));
            else if (setting.type() == String.class) setting.set(unquoteYamlString(rawValue));
            else if (setting.type().isEnum()) {
                setting.set(Enum.valueOf((Class<? extends Enum>) setting.type(), rawValue));
            }
        } catch (RuntimeException ignored) { }
    }
}
