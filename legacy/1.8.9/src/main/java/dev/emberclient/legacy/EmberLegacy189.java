package dev.emberclient.legacy;

import java.util.Locale;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

/** Minimal, isolated Forge 1.8.9 client adapter. */
@Mod(modid = EmberLegacy189.MOD_ID, name = "EMBER Client", version = "0.0.2",
        clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]")
public final class EmberLegacy189 {
    public static final String MOD_ID = "emberclient";
    static boolean fpsEnabled = true;
    static boolean coordinatesEnabled = true;
    static boolean directionEnabled = true;
    static boolean worldInfoEnabled = false;

    private static Path configPath;
    private static String lastConfigState = "";
    private final KeyBinding toggleFps = new KeyBinding("key.ember.fps", Keyboard.KEY_F6, "key.categories.ember");
    private final KeyBinding toggleCoordinates = new KeyBinding("key.ember.coordinates", Keyboard.KEY_F7, "key.categories.ember");
    private final KeyBinding toggleDirection = new KeyBinding("key.ember.direction", Keyboard.KEY_F5, "key.categories.ember");
    private final KeyBinding toggleWorldInfo = new KeyBinding("key.ember.world_info", Keyboard.KEY_F4, "key.categories.ember");

    @Mod.EventHandler
    public void initialize(FMLInitializationEvent event) {
        ClientRegistry.registerKeyBinding(toggleFps);
        ClientRegistry.registerKeyBinding(toggleCoordinates);
        ClientRegistry.registerKeyBinding(toggleDirection);
        ClientRegistry.registerKeyBinding(toggleWorldInfo);
        configPath = Minecraft.getMinecraft().mcDataDir.toPath().resolve("config/ember/client.yml");
        loadConfig();
        ClientCommandHandler.instance.registerCommand(new EmberLegacyCommand());
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        while (toggleFps.isPressed()) fpsEnabled = !fpsEnabled;
        while (toggleCoordinates.isPressed()) coordinatesEnabled = !coordinatesEnabled;
        while (toggleDirection.isPressed()) directionEnabled = !directionEnabled;
        while (toggleWorldInfo.isPressed()) worldInfoEnabled = !worldInfoEnabled;
        saveConfig();
    }


    private void loadConfig() {
        if (!Files.isRegularFile(configPath)) {
            saveConfig();
            return;
        }
        try {
            int version = 0;
            String feature = null;
            for (String line : Files.readAllLines(configPath, StandardCharsets.UTF_8)) {
                if (line.trim().isEmpty() || line.trim().startsWith("#")) continue;
                if (line.startsWith("version:")) version = Integer.parseInt(line.substring(8).trim());
                else if (line.startsWith("  ") && !line.startsWith("    ") && line.trim().endsWith(":")) {
                    feature = line.trim().substring(0, line.trim().length() - 1);
                } else if (line.startsWith("    ") && feature != null && line.trim().startsWith("enabled:")) {
                    boolean enabled = Boolean.parseBoolean(line.trim().substring(8).trim());
                    if ("fps".equals(feature)) fpsEnabled = enabled;
                    if ("coords".equals(feature)) coordinatesEnabled = enabled;
                    if ("direction".equals(feature)) directionEnabled = enabled;
                    if ("world_info".equals(feature)) worldInfoEnabled = enabled;
                }
            }
            if (version != 1) {
                fpsEnabled = true;
                coordinatesEnabled = true;
                directionEnabled = true;
                worldInfoEnabled = false;
            }
            lastConfigState = configState();
        } catch (IOException | NumberFormatException exception) {
            System.err.println("EMBER could not load legacy client.yml: " + exception.getMessage());
        }
    }

    private static String configState() {
        return fpsEnabled + "|" + coordinatesEnabled + "|" + directionEnabled + "|" + worldInfoEnabled;
    }

    private static void saveConfig() {
        if (configPath == null || configState().equals(lastConfigState)) return;
        Path temporary = null;
        try {
            Files.createDirectories(configPath.getParent());
            temporary = Files.createTempFile(configPath.getParent(), "ember-legacy-", ".tmp");
            String yaml = "# EMBER Forge 1.8.9 settings\nversion: 1\nfeatures:\n"
                    + "  fps:\n    enabled: " + fpsEnabled + "\n"
                    + "  coords:\n    enabled: " + coordinatesEnabled + "\n"
                    + "  direction:\n    enabled: " + directionEnabled + "\n"
                    + "  world_info:\n    enabled: " + worldInfoEnabled + "\n";
            Files.write(temporary, yaml.getBytes(StandardCharsets.UTF_8));
            try {
                Files.move(temporary, configPath, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, configPath, StandardCopyOption.REPLACE_EXISTING);
            }
            lastConfigState = configState();
        } catch (IOException exception) {
            System.err.println("EMBER could not save legacy client.yml: " + exception.getMessage());
        } finally {
            if (temporary != null) try { Files.deleteIfExists(temporary); } catch (IOException ignored) { }
        }
    }

    static void persistSettings() { saveConfig(); }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.thePlayer == null || minecraft.gameSettings.hideGUI) return;
        if (fpsEnabled) {
            minecraft.fontRendererObj.drawStringWithShadow(
                    "EMBER  |  " + Minecraft.getDebugFPS() + " FPS", 8, 8, 0xFFF2F5FA);
        }
        if (coordinatesEnabled) {
            int x = (int) Math.floor(minecraft.thePlayer.posX);
            int y = (int) Math.floor(minecraft.thePlayer.posY);
            int z = (int) Math.floor(minecraft.thePlayer.posZ);
            minecraft.fontRendererObj.drawStringWithShadow(
                    String.format(Locale.ROOT, "XYZ  %d / %d / %d", x, y, z), 8, 20, 0xFFB8C4D8);
        }
        if (worldInfoEnabled && minecraft.theWorld != null) {
            String dimension = minecraft.theWorld.provider.getDimensionName();
            String biome = minecraft.theWorld.getBiomeGenForCoords(minecraft.thePlayer.getPosition()).biomeName;
            minecraft.fontRendererObj.drawStringWithShadow(
                    "WORLD  " + dimension + "  ·  " + biome, 8, 44, 0xFFB8C4D8);
        }
        if (directionEnabled) {
            String[] headings = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
            float yaw = minecraft.thePlayer.rotationYaw;
            int index = Math.floorMod((int) Math.floor((yaw + 22.5f) / 45.0f) + 4, 8);
            int degrees = Math.floorMod(Math.round(yaw), 360);
            minecraft.fontRendererObj.drawStringWithShadow(
                    "FACING  " + headings[index] + "  ·  " + degrees + "°", 8, 32, 0xFFB69BFF);
        }
    }
}


// Lab-test anchors:
// World Info:
