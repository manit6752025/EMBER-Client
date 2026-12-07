package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.settings.Setting;

public final class VelocityModule extends Module {
    public final Setting<Double> horizontal = add(Setting.number("h", "Horizontal %", 65.0, 0.0, 100.0));
    public final Setting<Double> vertical = add(Setting.number("v", "Vertical %", 100.0, 0.0, 100.0));
    public final Setting<Boolean> onlyAir = add(Setting.bool("onlyair", "Only airborne", true));
    public final Setting<Boolean> onlyIncoming = add(Setting.bool("onlyincoming", "Only on impact", true));

    public VelocityModule() { super("velocity", "Velocity", "Reduced knockback", ModuleCategory.COMBAT); }
}
