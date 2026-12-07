package dev.emberclient.fabric.modules;

import dev.emberclient.core.module.Module;
import dev.emberclient.core.module.ModuleCategory;
import dev.emberclient.core.settings.Setting;
import dev.emberclient.core.util.Humanizer;

public final class ReachModule extends Module {
    public final Setting<Double> min = add(Setting.number("min", "Min", 3.0, 2.5, 6.0));
    public final Setting<Double> max = add(Setting.number("max", "Max", 3.15, 2.5, 6.0));
    public final Setting<Double> jitter = add(Setting.number("jitter", "Jitter %", 0.03, 0.0, 0.3));
    public final Setting<Boolean> decay = add(Setting.bool("decay", "Decay after hit", true));

    private long lastHit;
    private double current = 3.0;

    public ReachModule() { super("reach", "Reach", "Extended attack range", ModuleCategory.COMBAT); }

    public double currentReach() {
        if (!isEnabled()) return 0;
        if (!decay.value() || System.currentTimeMillis() - lastHit > 900) current = roll();
        else current = Math.max(min.value(), current - 0.05);
        return current;
    }

    public void onAttack() { lastHit = System.currentTimeMillis(); }

    private double roll() {
        double base = min.value() + Math.random() * (max.value() - min.value());
        return Humanizer.jitter(base, jitter.value());
    }
}
