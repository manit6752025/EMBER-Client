package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.settings.Setting;

public final class TimerModule extends Module {
    public final Setting<Double> speed = add(Setting.number("speed", "Speed", 1.04, 0.5, 2.0));

    private double carry;

    public TimerModule() { super("timer", "Timer", "Client tick rate", ModuleCategory.PLAYER); }

    public int scale(int vanillaTicks) {
        carry += (speed.value() - 1.0) * vanillaTicks;
        int extra = (int) carry;
        carry -= extra;
        return Math.max(0, vanillaTicks + extra);
    }
}
