package dev.emberclient.fabric;

import dev.emberclient.core.module.ModuleRegistry;
import dev.emberclient.fabric.modules.*;

public final class EmberModules {
    public static final ModuleRegistry REGISTRY = new ModuleRegistry();
    public static AnticheatProfile currentProfile = AnticheatProfile.VANILLA;

    public static final AmbienceModule AMBIENCE = new AmbienceModule();
    public static final AntibotModule ANTIBOT = new AntibotModule();
    public static final AuraModule AURA = new AuraModule();
    public static final AutocompleteModule AUTOCOMPLETE = new AutocompleteModule();
    public static final AutodropModule AUTODROP = new AutodropModule();
    public static final AutoqueueModule AUTOQUEUE = new AutoqueueModule();
    public static final AutosignModule AUTOSIGN = new AutosignModule();
    public static final BetterchatModule BETTERCHAT = new BetterchatModule();
    public static final BlocklistModule BLOCKLIST = new BlocklistModule();
    public static final BookbotModule BOOKBOT = new BookbotModule();
    public static final CameratweaksModule CAMERATWEAKS = new CameratweaksModule();
    public static final ChamsModule CHAMS = new ChamsModule();
    public static final ChunkdebuggerModule CHUNKDEBUGGER = new ChunkdebuggerModule();
    public static final EspModule ESP = new EspModule();
    public static final HeadlessModule HEADLESS = new HeadlessModule();
    public static final HolefinderModule HOLEFINDER = new HolefinderModule();
    public static final ItemhighlightModule ITEMHIGHLIGHT = new ItemhighlightModule();
    public static final LogoutspotModule LOGOUTSPOT = new LogoutspotModule();
    public static final LsdModule LSD = new LsdModule();
    public static final NametagsModule NAMETAGS = new NametagsModule();
    public static final NoSlowModule NOSLOW = new NoSlowModule();
    public static final OverlayhudModule OVERLAYHUD = new OverlayhudModule();
    public static final PacketloggerModule PACKETLOGGER = new PacketloggerModule();
    public static final ReachModule REACH = new ReachModule();
    public static final ScaffoldModule SCAFFOLD = new ScaffoldModule();
    public static final ServerSpoofModule SERVERSPOOF = new ServerSpoofModule();
    public static final SpeedModule SPEED = new SpeedModule();
    public static final SprintModule SPRINT = new SprintModule();
    public static final StashfinderModule STASHFINDER = new StashfinderModule();
    public static final StepModule STEP = new StepModule();
    public static final TimerModule TIMER = new TimerModule();
    public static final ToomanyhaxModule TOOMANYHAX = new ToomanyhaxModule();
    public static final VelocityModule VELOCITY = new VelocityModule();

    public static void registerAll() {
        REGISTRY.register(AMBIENCE);
        REGISTRY.register(ANTIBOT);
        REGISTRY.register(AURA);
        REGISTRY.register(AUTOCOMPLETE);
        REGISTRY.register(AUTODROP);
        REGISTRY.register(AUTOQUEUE);
        REGISTRY.register(AUTOSIGN);
        REGISTRY.register(BETTERCHAT);
        REGISTRY.register(BLOCKLIST);
        REGISTRY.register(BOOKBOT);
        REGISTRY.register(CAMERATWEAKS);
        REGISTRY.register(CHAMS);
        REGISTRY.register(CHUNKDEBUGGER);
        REGISTRY.register(ESP);
        REGISTRY.register(HEADLESS);
        REGISTRY.register(HOLEFINDER);
        REGISTRY.register(ITEMHIGHLIGHT);
        REGISTRY.register(LOGOUTSPOT);
        REGISTRY.register(LSD);
        REGISTRY.register(NAMETAGS);
        REGISTRY.register(NOSLOW);
        REGISTRY.register(OVERLAYHUD);
        REGISTRY.register(PACKETLOGGER);
        REGISTRY.register(REACH);
        REGISTRY.register(SCAFFOLD);
        REGISTRY.register(SERVERSPOOF);
        REGISTRY.register(SPEED);
        REGISTRY.register(SPRINT);
        REGISTRY.register(STASHFINDER);
        REGISTRY.register(STEP);
        REGISTRY.register(TIMER);
        REGISTRY.register(TOOMANYHAX);
        REGISTRY.register(VELOCITY);
    }
}
