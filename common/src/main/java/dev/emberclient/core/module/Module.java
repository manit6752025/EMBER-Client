package dev.emberclient.core.module;

import dev.emberclient.core.settings.Setting;
import java.util.ArrayList;
import java.util.List;
import org.lwjgl.glfw.GLFW;

public abstract class Module {
    private final String id, displayName, description;
    private final ModuleCategory category;
    private final List<Setting<?>> settings = new ArrayList<>();
    private int key = GLFW.GLFW_KEY_UNKNOWN;
    private boolean enabled;
    private boolean visible = true;

    protected Module(String id, String name, String desc, ModuleCategory category) {
        this.id = id; this.displayName = name; this.description = desc; this.category = category;
    }

    public void onTick() { }
    protected void onEnable() { }
    protected void onDisable() { }

    protected <S extends Setting<?>> S add(S setting) { settings.add(setting); return setting; }

    public final String id() { return id; }
    public final String displayName() { return displayName; }
    public final String description() { return description; }
    public final ModuleCategory category() { return category; }
    public final List<Setting<?>> settings() { return settings; }
    public final boolean isEnabled() { return enabled; }
    public final boolean isVisible() { return visible; }
    public final void setVisible(boolean v) { visible = v; }
    public final int key() { return key; }
    public final void setKey(int k) { key = k; }

    public final void setEnabled(boolean value) {
        if (enabled == value) return;
        if (value) { enabled = true; onEnable(); }
        else { try { onDisable(); } finally { enabled = false; } }
    }

    public final void toggle() { setEnabled(!enabled); }
}
