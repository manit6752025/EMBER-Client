package dev.emberclient.fabric;

import dev.emberclient.core.module.ModuleRegistry;
import dev.emberclient.fabric.modules.*;

public final class EmberModules {
    public static final ModuleRegistry REGISTRY = new ModuleRegistry();
    public static AnticheatProfile currentProfile = AnticheatProfile.VANILLA;

    public static final AuraModule AURA = new AuraModule();
    public static final EspModule ESP = new EspModule();
    public static final NoSlowModule NOSLOW = new NoSlowModule();
    public static final ReachModule REACH = new ReachModule();
    public static final ScaffoldModule SCAFFOLD = new ScaffoldModule();
    public static final SpeedModule SPEED = new SpeedModule();
    public static final SprintModule SPRINT = new SprintModule();
    public static final StepModule STEP = new StepModule();
    public static final TimerModule TIMER = new TimerModule();
    public static final VelocityModule VELOCITY = new VelocityModule();

    public static void registerAll() {
        REGISTRY.register(AURA);
        REGISTRY.register(ESP);
        REGISTRY.register(NOSLOW);
        REGISTRY.register(REACH);
        REGISTRY.register(SCAFFOLD);
        REGISTRY.register(SPEED);
        REGISTRY.register(SPRINT);
        REGISTRY.register(STEP);
        REGISTRY.register(TIMER);
        REGISTRY.register(VELOCITY);
    }
}
