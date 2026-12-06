package dev.emberclient.fabric;

import java.nio.file.Path;
import net.minecraft.client.MinecraftClient;

final class MinecraftConfig {
    private MinecraftConfig() { }
    static Path path() {
        return MinecraftClient.getInstance().runDirectory.toPath()
                .resolve("config").resolve("ember").resolve("keybinds.properties");
    }
}
