package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.settings.Setting;

public final class NoSlowModule extends Module {
    /** 0.2 is vanilla, 1.0 is none. Prediction anticheats flag 1.0. */
    public final Setting<Double> factor = add(Setting.number("factor", "Speed factor", 0.75, 0.2, 1.0));

    public NoSlowModule() { super("noslow", "NoSlow", "Item-use slowdown reduction", ModuleCategory.MOVEMENT); }
}
