package dev.emberclient.legacy;

import java.util.Locale;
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

    private final KeyBinding toggleFps = new KeyBinding("key.ember.fps", Keyboard.KEY_F6, "key.categories.ember");
    private final KeyBinding toggleCoordinates = new KeyBinding("key.ember.coordinates", Keyboard.KEY_F7, "key.categories.ember");
    private final KeyBinding toggleDirection = new KeyBinding("key.ember.direction", Keyboard.KEY_F5, "key.categories.ember");

    @Mod.EventHandler
    public void initialize(FMLInitializationEvent event) {
        ClientRegistry.registerKeyBinding(toggleFps);
        ClientRegistry.registerKeyBinding(toggleCoordinates);
        ClientRegistry.registerKeyBinding(toggleDirection);
        ClientCommandHandler.instance.registerCommand(new EmberLegacyCommand());
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        while (toggleFps.isPressed()) fpsEnabled = !fpsEnabled;
        while (toggleCoordinates.isPressed()) coordinatesEnabled = !coordinatesEnabled;
        while (toggleDirection.isPressed()) directionEnabled = !directionEnabled;
    }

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
